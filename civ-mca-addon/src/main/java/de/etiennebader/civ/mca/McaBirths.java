package de.etiennebader.civ.mca;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.VillagerFactory;
import net.conczin.mca.entity.ai.relationship.Gender;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;

import java.util.Optional;
import java.util.UUID;

/** Kinder von MCA-Eltern kommen als MCA-Baby zur Welt, mit gemischten Genen der Eltern. */
final class McaBirths {

    private McaBirths() {
    }

    static Optional<Villager> create(ServerLevel level, Villager parent, UUID childId) {
        if (!(parent instanceof VillagerEntityMCA mother)) {
            return Optional.empty();
        }
        VillagerEntityMCA other = mother.getRelationships().getPartnerUUID()
                .map(level::getEntity)
                .filter(VillagerEntityMCA.class::isInstance)
                .map(VillagerEntityMCA.class::cast)
                .orElse(mother);
        Gender gender = level.getRandom().nextBoolean() ? Gender.MALE : Gender.FEMALE;
        VillagerEntityMCA baby = VillagerFactory.newVillager(level)
                .withGender(gender)
                .withPosition(parent)
                .build(EntitySpawnReason.BREEDING);
        if (baby == null) {
            return Optional.empty();
        }
        baby.getGenetics().combine(mother.getGenetics(), other.getGenetics());
        return Optional.of(baby);
    }
}
