package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import net.minecraft.resources.ResourceLocation;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.ClientConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public final class InnateSlotAssignments {
    private InnateSlotAssignments() {}

    public static boolean toggleSpellInSlot(int slot, ResourceLocation spellId) {
        List<String> updatedSlots = withSpellToggledInSlot(ClientConfig.SLOT_SPELLS.get(), slot, spellId.toString());
        ClientConfig.SLOT_SPELLS.set(updatedSlots);
        ClientConfig.SLOT_SPELLS.save();
        return updatedSlots.get(slot).equals(spellId.toString());
    }

    public static Optional<ResourceLocation> spellInSlot(int slot) {
        return spellInSlot(ClientConfig.SLOT_SPELLS.get(), slot);
    }

    public static OptionalInt slotNumberOf(ResourceLocation spellId) {
        return slotNumberOf(ClientConfig.SLOT_SPELLS.get(), spellId.toString());
    }

    static List<String> withSpellToggledInSlot(List<? extends String> storedSlots, int slot, String spellId) {
        List<String> slots = paddedToSlotCount(storedSlots);
        boolean wasAlreadyInThisSlot = slots.get(slot).equals(spellId);
        slots.replaceAll(existing -> existing.equals(spellId) ? ClientConfig.EMPTY_INNATE_SLOT : existing);
        slots.set(slot, wasAlreadyInThisSlot ? ClientConfig.EMPTY_INNATE_SLOT : spellId);
        return List.copyOf(slots);
    }

    static Optional<ResourceLocation> spellInSlot(List<? extends String> storedSlots, int slot) {
        if (slot >= storedSlots.size() || storedSlots.get(slot).isEmpty()) return Optional.empty();
        return Optional.ofNullable(ResourceLocation.tryParse(storedSlots.get(slot)));
    }

    static OptionalInt slotNumberOf(List<? extends String> storedSlots, String spellId) {
        int slot = storedSlots.indexOf(spellId);
        boolean isAssigned = slot >= 0 && slot < ClientConfig.INNATE_SLOT_COUNT;
        return isAssigned ? OptionalInt.of(slot + 1) : OptionalInt.empty();
    }

    private static List<String> paddedToSlotCount(List<? extends String> storedSlots) {
        List<String> slots = new ArrayList<>(ClientConfig.INNATE_SLOT_COUNT);
        for (int slot = 0; slot < ClientConfig.INNATE_SLOT_COUNT; slot++) {
            slots.add(slot < storedSlots.size() ? storedSlots.get(slot) : ClientConfig.EMPTY_INNATE_SLOT);
        }
        return slots;
    }
}
