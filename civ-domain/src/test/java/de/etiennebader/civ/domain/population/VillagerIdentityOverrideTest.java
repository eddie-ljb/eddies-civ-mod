package de.etiennebader.civ.domain.population;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class VillagerIdentityOverrideTest {

    @Test
    void overrideReplacesNameAndGenderUntilForgotten() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-00000000abcd");
        String derived = VillagerIdentity.nameOf(id);
        Gender derivedGender = VillagerIdentity.genderOf(id);
        Gender other = derivedGender == Gender.FEMALE ? Gender.MALE : Gender.FEMALE;

        VillagerIdentity.override(id, "Isolde Test", other);
        try {
            assertEquals("Isolde Test", VillagerIdentity.nameOf(id));
            assertEquals(other, VillagerIdentity.genderOf(id));
            assertEquals("Isolde Test", VillagerIdentity.of(new de.etiennebader.civ.domain.actor.PersonRef(
                    new de.etiennebader.civ.domain.shared.PersonId(id))).fullName());
        } finally {
            VillagerIdentity.forget(id);
        }
        assertEquals(derived, VillagerIdentity.nameOf(id));
        assertEquals(derivedGender, VillagerIdentity.genderOf(id));
        assertNotEquals("Isolde Test", VillagerIdentity.nameOf(id));
    }
}
