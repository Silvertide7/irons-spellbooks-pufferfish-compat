package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import net.minecraft.resources.ResourceLocation;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrant;

import java.util.List;
import java.util.Optional;

public final class ClientInnateState {
    private static List<InnateSpellGrant> pool = List.of();
    private static int selectedIndex = 0;

    private ClientInnateState() {}

    public static List<InnateSpellGrant> pool() {
        return pool;
    }

    public static int selectedIndex() {
        return selectedIndex;
    }

    public static Optional<InnateSpellGrant> selectedGrant() {
        if (selectedIndex >= pool.size()) return Optional.empty();
        return Optional.of(pool.get(selectedIndex));
    }

    public static boolean containsSpell(ResourceLocation spellId) {
        return pool.stream().anyMatch(grant -> grant.spell().equals(spellId));
    }

    public static void replacePool(List<InnateSpellGrant> nextPool) {
        Optional<ResourceLocation> previouslySelectedSpell = selectedGrant().map(InnateSpellGrant::spell);
        pool = List.copyOf(nextPool);
        selectedIndex = 0;
        previouslySelectedSpell.ifPresent(ClientInnateState::selectSpell);
    }

    public static void selectSpell(ResourceLocation spellId) {
        for (int index = 0; index < pool.size(); index++) {
            if (pool.get(index).spell().equals(spellId)) {
                selectedIndex = index;
                return;
            }
        }
    }

    public static void cycleNext() {
        cycleBy(1);
    }

    public static void cyclePrevious() {
        cycleBy(-1);
    }

    private static void cycleBy(int step) {
        if (pool.isEmpty()) return;
        selectedIndex = Math.floorMod(selectedIndex + step, pool.size());
    }
}
