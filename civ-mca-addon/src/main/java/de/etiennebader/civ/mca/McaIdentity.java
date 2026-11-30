package de.etiennebader.civ.mca;

import de.etiennebader.civ.domain.population.Gender;
import de.etiennebader.civ.domain.population.VillagerIdentity;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntityTypeTest;

/** MCA-Villager behalten Namen und Geschlecht aus MCA; die Zivilisation übernimmt beides. */
final class McaIdentity {

    private McaIdentity() {
    }

    static void apply(VillagerEntityMCA villager) {
        VillagerIdentity.override(villager.getUUID(), villager.getName().getString(), genderOf(villager));
    }

    static void release(VillagerEntityMCA villager) {
        VillagerIdentity.forget(villager.getUUID());
    }

    /** Umbenennungen in MCA (Namensfeld, Spieler-Eingabe) nachziehen. */
    static void refresh(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (VillagerEntityMCA villager : loaded(level)) {
                apply(villager);
            }
        }
    }

    static java.util.List<VillagerEntityMCA> loaded(ServerLevel level) {
        java.util.List<VillagerEntityMCA> found = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.Entity entity : level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Entity.class),
                candidate -> candidate instanceof VillagerEntityMCA && candidate.isAlive())) {
            found.add((VillagerEntityMCA) entity);
        }
        return found;
    }

    static Gender genderOf(VillagerEntityMCA villager) {
        return switch (villager.getGenetics().getGender()) {
            case FEMALE -> Gender.FEMALE;
            case MALE -> Gender.MALE;
            default -> Gender.DIVERSE;
        };
    }
}
