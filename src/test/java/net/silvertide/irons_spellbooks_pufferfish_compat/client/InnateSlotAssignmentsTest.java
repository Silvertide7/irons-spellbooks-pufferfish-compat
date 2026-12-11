package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InnateSlotAssignmentsTest {
    private static final String FIREBALL = "irons_spellbooks:fireball";
    private static final String HEAL = "irons_spellbooks:heal";

    @Test
    void bindingASpellMovesItOutOfItsPreviousSlot() {
        List<String> next = InnateSlotAssignments.withSpellToggledInSlot(List.of(FIREBALL, HEAL), 1, FIREBALL);

        assertEquals(List.of("", FIREBALL, "", "", "", "", "", "", ""), next);
    }

    @Test
    void bindingTheSameSpellToItsOwnSlotClearsIt() {
        List<String> next = InnateSlotAssignments.withSpellToggledInSlot(List.of(FIREBALL), 0, FIREBALL);

        assertEquals(Optional.empty(), InnateSlotAssignments.spellInSlot(next, 0));
    }

    @Test
    void shortOrEmptyConfigListsReadAsEmptySlots() {
        assertEquals(Optional.empty(), InnateSlotAssignments.spellInSlot(List.of(), 8));
        assertEquals(Optional.of(ResourceLocation.parse(HEAL)),
                InnateSlotAssignments.spellInSlot(List.of("", HEAL), 1));
    }

    @Test
    void unparseableStoredIdReadsAsEmptySlot() {
        assertEquals(Optional.empty(), InnateSlotAssignments.spellInSlot(List.of("Not A Valid Id"), 0));
    }

    @Test
    void entriesBeyondTheSlotCountAreDropped() {
        List<String> tooManySlots = List.of("", "", "", "", "", "", "", "", "", HEAL);

        assertEquals(9, InnateSlotAssignments.withSpellToggledInSlot(tooManySlots, 0, FIREBALL).size());
        assertEquals(OptionalInt.empty(), InnateSlotAssignments.slotNumberOf(tooManySlots, HEAL));
    }

    @Test
    void slotNumbersAreOneBased() {
        assertEquals(OptionalInt.of(2), InnateSlotAssignments.slotNumberOf(List.of("", HEAL), HEAL));
        assertEquals(OptionalInt.empty(), InnateSlotAssignments.slotNumberOf(List.of("", HEAL), FIREBALL));
    }

    @Test
    void bindingOverAnOccupiedSlotReplacesItsSpell() {
        List<String> next = InnateSlotAssignments.withSpellToggledInSlot(List.of(HEAL), 0, FIREBALL);

        assertEquals(OptionalInt.of(1), InnateSlotAssignments.slotNumberOf(next, FIREBALL));
        assertEquals(OptionalInt.empty(), InnateSlotAssignments.slotNumberOf(next, HEAL));
    }
}
