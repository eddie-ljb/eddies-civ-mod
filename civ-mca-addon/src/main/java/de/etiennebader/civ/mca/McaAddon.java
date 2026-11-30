package de.etiennebader.civ.mca;

import de.etiennebader.civ.api.CivApi;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Verbindet Eddies Civ Mod mit MCA Reborn. Dank {@code VillagerEntityMCA extends Villager} behandelt der Kern MCA-Dorfbewohner
 * schon als Bürger (Zählung, Tod, Menü, Hochzeiten, Skins nach Beruf entfallen bei MCA, weil MCA eigene Modelle zeichnet).
 * Dieses Add-on gleicht an drei Stellen an:
 * <ul>
 *   <li>Name und Geschlecht eines MCA-Villagers gelten auch in Ausweisen, Zeitungen, Gerichtsakten usw. ({@link McaIdentity});</li>
 *   <li>Ehen in MCA und in der Zivilisation bleiben deckungsgleich ({@link McaMarriages});</li>
 *   <li>Kinder, die die Zivilisation zur Welt bringt, erscheinen als MCA-Babys ({@link McaBirths}).</li>
 * </ul>
 */
public final class McaAddon implements ModInitializer {

    public static final String MOD_ID = "eddies-civ-mca-addon";

    static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Alle 10 Sekunden abgleichen, wie die Volkszählung im Kern. */
    private static final int INTERVAL = 200;

    private final McaMarriages marriages = new McaMarriages();
    private int ticks;

    @Override
    public void onInitialize() {
        CivApi.registerBirthSpawner(McaBirths::create);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof VillagerEntityMCA villager) {
                McaIdentity.apply(villager);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof VillagerEntityMCA villager) {
                McaIdentity.release(villager);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof VillagerEntityMCA villager) {
                McaIdentity.release(villager);
                marriages.forget(villager.getUUID());
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks < INTERVAL) {
                return;
            }
            ticks = 0;
            CivApi.server().ifPresent(civ -> {
                try {
                    McaIdentity.refresh(server);
                    marriages.sync(server, civ);
                } catch (RuntimeException e) {
                    // Ein Fehler beim Abgleich darf den Server nicht stoppen; beim nächsten Durchgang wird es erneut versucht.
                    LOGGER.error("Abgleich mit MCA fehlgeschlagen", e);
                }
            });
        });
        LOGGER.info("Eddies Civ Mod x MCA Reborn initialisiert");
    }
}
