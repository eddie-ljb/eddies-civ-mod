package de.etiennebader.civ.mca;

import de.etiennebader.civ.domain.actor.PersonRef;
import de.etiennebader.civ.domain.family.FamilyRegistry;
import de.etiennebader.civ.domain.shared.PersonId;
import de.etiennebader.civ.server.CivServer;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.relationship.AgeState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Hält Ehen in MCA und in der Zivilisation gleich. MCA gewinnt: heiratet oder trennt MCA, folgt die Zivilisation.
 * Nur wenn die Zivilisation zwei MCA-Villager verheiratet (ihre Partnersuche), heiratet MCA nach. Gemerkt wird, wer in
 * MCA schon verheiratet war; so lässt sich eine Scheidung in MCA von einer erst in der Zivilisation geschlossenen Ehe
 * unterscheiden. Nach einem Neustart ist die Liste leer, eine in der Ausfallzeit geschiedene MCA-Ehe lebt deshalb in
 * MCA wieder auf, statt in der Zivilisation zu enden.
 */
final class McaMarriages {

    private final Set<UUID> marriedInMca = new HashSet<>();

    void forget(UUID villager) {
        marriedInMca.remove(villager);
    }

    void sync(MinecraftServer server, CivServer civ) {
        FamilyRegistry registry = civ.family().registry();
        var today = civ.calendar().today();
        Map<UUID, VillagerEntityMCA> loaded = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (VillagerEntityMCA villager : McaIdentity.loaded(level)) {
                if (villager.getAgeState() == AgeState.ADULT) {
                    loaded.put(villager.getUUID(), villager);
                }
            }
        }
        for (VillagerEntityMCA villager : loaded.values()) {
            PersonRef me = ref(villager.getUUID());
            Optional<UUID> partnerId = villager.getRelationships().isMarried()
                    ? villager.getRelationships().getPartnerUUID() : Optional.empty();
            VillagerEntityMCA partner = partnerId.map(loaded::get).orElse(null);
            if (partner != null) {
                marriedInMca.add(villager.getUUID());
                if (!registry.isMarried(me) && !registry.isMarried(ref(partner.getUUID()))) {
                    registry.marry(me, ref(partner.getUUID()), today);
                }
            } else if (partnerId.isEmpty()) {
                mcaSingle(registry, today, loaded, villager, me);
            }
        }
    }

    private void mcaSingle(FamilyRegistry registry, de.etiennebader.civ.domain.shared.Day today,
            Map<UUID, VillagerEntityMCA> loaded, VillagerEntityMCA villager, PersonRef me) {
        Optional<PersonRef> spouse = registry.spouseOf(me);
        if (spouse.isEmpty()) {
            marriedInMca.remove(villager.getUUID());
            return;
        }
        if (marriedInMca.remove(villager.getUUID())) {
            // war in MCA verheiratet, jetzt nicht mehr: Scheidung oder Witwenstand
            registry.divorce(me, today);
            return;
        }
        VillagerEntityMCA partner = loaded.get(spouse.get().uuid());
        if (partner != null && !partner.getRelationships().isMarried()) {
            // Die Zivilisation hat die beiden verheiratet: MCA zieht nach.
            villager.getRelationships().marry(partner);
            partner.getRelationships().marry(villager);
            marriedInMca.add(villager.getUUID());
            marriedInMca.add(partner.getUUID());
        }
    }

    private static PersonRef ref(UUID uuid) {
        return new PersonRef(new PersonId(uuid));
    }
}
