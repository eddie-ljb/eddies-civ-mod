package de.etiennebader.civ.api;

import de.etiennebader.civ.domain.law.ExtensionParameters;
import de.etiennebader.civ.domain.law.ParameterKey;
import de.etiennebader.civ.fabric.CivServerHost;
import de.etiennebader.civ.server.CivServer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;

/**
 * Einstieg der Third-Party-API (#51): fremde Mods melden hier Gesetze an, die Spieler in Eddies Civ Mod
 * beschließen können, und fragen mit {@link CivLaw#permits} ab, ob eine Handlung erlaubt ist.
 *
 * <pre>{@code
 * // Entrypoint "eddies-civ-mod:api"
 * public final class Ae2Compat implements CivModApi {
 *     public static CivLaw ME_SYSTEMS;
 *
 *     public void onCivApi() {
 *         ME_SYSTEMS = CivApi.registerLaw("ae2", "me_systems_allowed", CivLaw.Scope.TERRITORY);
 *     }
 * }
 * // an der Stelle im Mod-Code, z. B. beim Öffnen des ME-Terminals:
 * if (!Ae2Compat.ME_SYSTEMS.permits(player, level, pos)) return InteractionResult.FAIL;
 * }</pre>
 *
 * <p>Gesetze müssen vor dem Serverstart angemeldet werden. Spielstände überleben das Entfernen einer Mod:
 * Gesetze unbekannter Mod-Parameter werden beim Laden verworfen.
 */
public final class CivApi {

    /** Name des Fabric-Entrypoints, den fremde Mods in der {@code fabric.mod.json} eintragen. */
    public static final String ENTRYPOINT = "eddies-civ-mod:api";

    private static final Logger LOGGER = LoggerFactory.getLogger("eddies-civ-mod/api");

    private static volatile CivServerHost host;

    private CivApi() {
    }

    /**
     * Meldet ein Gesetz an, das eine Gemeinde per Recht auf erlaubt/verboten stellt. Standard: erlaubt.
     *
     * @param modId der Namensraum, meist die Mod-ID ({@code a-z}, {@code 0-9}, {@code _})
     * @param name  Name des Gesetzes im Namensraum, z. B. {@code me_systems_allowed}
     * @param scope wessen Recht gilt
     * @return Handle, mit dem die Mod abfragt; bei erneutem Aufruf mit denselben Angaben dasselbe Gesetz
     * @throws IllegalArgumentException bei ungültiger oder kollidierender ID
     * @throws IllegalStateException    wenn der Server schon gestartet ist
     */
    public static CivLaw registerLaw(String modId, String name, CivLaw.Scope scope) {
        Objects.requireNonNull(modId, "modId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(scope, "scope");
        ParameterKey<Boolean> key = ExtensionParameters.register(
                ParameterKey.of(modId + "." + name, Boolean.class, true));
        return new CivLaw(key, scope.internal());
    }

    /** Geschlecht eines Dorfbewohners für {@link #overrideVillagerIdentity}. */
    public enum Sex {
        FEMALE, MALE, DIVERSE
    }

    /**
     * Gibt einem Dorfbewohner Namen und Geschlecht vor, die überall in der Zivilisation gelten (Ausweis, Zeitung,
     * Gerichtsakte, Menüs). Nur im Speicher: die Zusatz-Mod setzt sie beim Laden des Dorfbewohners neu.
     */
    public static void overrideVillagerIdentity(java.util.UUID villager, String name, Sex sex) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(sex, "sex");
        de.etiennebader.civ.domain.population.VillagerIdentity.override(villager, name,
                de.etiennebader.civ.domain.population.Gender.valueOf(sex.name()));
    }

    /** Nimmt {@link #overrideVillagerIdentity} zurück. */
    public static void forgetVillagerIdentity(java.util.UUID villager) {
        de.etiennebader.civ.domain.population.VillagerIdentity.forget(villager);
    }

    /** Erzeugt das Baby-Entity für eine Geburt; Zusatz-Mods (z. B. MCA) können so eigene Dorfbewohner einsetzen. */
    @FunctionalInterface
    public interface BirthSpawner {
        /**
         * @param level  Welt, in der das Kind erscheint
         * @param parent ein Elternteil, bei dem das Kind erscheint
         * @param childId feste UUID, die das Kind tragen muss
         * @return das noch nicht eingefügte Baby, oder leer, wenn dieser Spawner nicht zuständig ist
         */
        Optional<net.minecraft.world.entity.npc.villager.Villager> create(
                net.minecraft.server.level.ServerLevel level,
                net.minecraft.world.entity.npc.villager.Villager parent, java.util.UUID childId);
    }

    private static final java.util.List<BirthSpawner> BIRTH_SPAWNERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Meldet einen Geburts-Spawner an; der erste zuständige gewinnt, sonst entsteht ein Vanilla-Dorfbewohner. */
    public static void registerBirthSpawner(BirthSpawner spawner) {
        BIRTH_SPAWNERS.add(Objects.requireNonNull(spawner, "spawner"));
    }

    /** Intern: Baby von einem angemeldeten Spawner, falls einer zuständig ist. */
    public static Optional<net.minecraft.world.entity.npc.villager.Villager> spawnBirth(
            net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.npc.villager.Villager parent,
            java.util.UUID childId) {
        for (BirthSpawner spawner : BIRTH_SPAWNERS) {
            Optional<net.minecraft.world.entity.npc.villager.Villager> baby = spawner.create(level, parent, childId);
            if (baby.isPresent()) {
                return baby;
            }
        }
        return Optional.empty();
    }

    /** Die laufende Zivilisation; leer, solange kein Server läuft. Für Zusatz-Mods zugänglich. */
    public static Optional<CivServer> server() {
        CivServerHost current = host;
        return current == null ? Optional.empty() : current.current();
    }

    /** Intern: verbindet die API mit dem Server-Host. */
    public static void bind(CivServerHost serverHost) {
        host = Objects.requireNonNull(serverHost, "serverHost");
    }

    /** Intern: ruft die Entrypoints aller Mods auf, damit sie ihre Gesetze anmelden. */
    public static void collectRegistrations() {
        for (var entrypoint : FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, CivModApi.class)) {
            try {
                entrypoint.getEntrypoint().onCivApi();
            } catch (RuntimeException e) {
                // Eine fehlerhafte fremde Mod darf Eddies Civ Mod nicht am Start hindern.
                LOGGER.error("Civ-API von {} konnte nicht angemeldet werden",
                        entrypoint.getProvider().getMetadata().getId(), e);
            }
        }
    }
}
