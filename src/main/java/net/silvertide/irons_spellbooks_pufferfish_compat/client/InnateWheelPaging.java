package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import java.util.List;
import java.util.OptionalInt;

public final class InnateWheelPaging {
    public static final int SPELLS_PER_PAGE = 8;

    private InnateWheelPaging() {}

    public static int pageCount(int totalSpells) {
        return Math.max(1, (totalSpells + SPELLS_PER_PAGE - 1) / SPELLS_PER_PAGE);
    }

    public static int pageContaining(int spellIndex) {
        return Math.max(0, spellIndex) / SPELLS_PER_PAGE;
    }

    public static int wrapPage(int page, int totalSpells) {
        return Math.floorMod(page, pageCount(totalSpells));
    }

    public static <T> List<T> spellsOnPage(List<T> allSpells, int page) {
        int start = Math.min(page * SPELLS_PER_PAGE, allSpells.size());
        int end = Math.min(start + SPELLS_PER_PAGE, allSpells.size());
        return allSpells.subList(start, end);
    }

    public static OptionalInt indexOnPage(int spellIndex, int page, int totalSpells) {
        boolean isOnPage = spellIndex >= 0 && spellIndex < totalSpells && pageContaining(spellIndex) == page;
        return isOnPage ? OptionalInt.of(spellIndex % SPELLS_PER_PAGE) : OptionalInt.empty();
    }
}
