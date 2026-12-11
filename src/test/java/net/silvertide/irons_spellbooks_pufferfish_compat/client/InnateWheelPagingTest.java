package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InnateWheelPagingTest {
    private static final List<Integer> NINETEEN_SPELLS = IntStream.range(0, 19).boxed().toList();

    @Test
    void splitsIntoFullPagesThenRemainder() {
        assertEquals(3, InnateWheelPaging.pageCount(19));
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7), InnateWheelPaging.spellsOnPage(NINETEEN_SPELLS, 0));
        assertEquals(List.of(16, 17, 18), InnateWheelPaging.spellsOnPage(NINETEEN_SPELLS, 2));
    }

    @Test
    void emptyOrSmallPoolsHaveOnePage() {
        assertEquals(1, InnateWheelPaging.pageCount(0));
        assertEquals(1, InnateWheelPaging.pageCount(8));
        assertEquals(List.of(), InnateWheelPaging.spellsOnPage(List.of(), 0));
    }

    @Test
    void exactMultiplesDoNotAddAnEmptyPage() {
        assertEquals(2, InnateWheelPaging.pageCount(16));
    }

    @Test
    void pagesWrapInBothDirections() {
        assertEquals(2, InnateWheelPaging.wrapPage(-1, 19));
        assertEquals(0, InnateWheelPaging.wrapPage(3, 19));
    }

    @Test
    void pageFallsBackToTheFirstWhenThePoolShrinksToOnePage() {
        assertEquals(0, InnateWheelPaging.wrapPage(2, 8));
    }

    @Test
    void findsThePageHoldingASpellIndex() {
        assertEquals(0, InnateWheelPaging.pageContaining(7));
        assertEquals(1, InnateWheelPaging.pageContaining(8));
    }

    @Test
    void pagePastTheEndIsEmpty() {
        assertEquals(List.of(), InnateWheelPaging.spellsOnPage(NINETEEN_SPELLS, 5));
    }

    @Test
    void indexOnPageIsEmptyForSpellsOnOtherPagesOrOutsideThePool() {
        assertEquals(OptionalInt.of(2), InnateWheelPaging.indexOnPage(18, 2, 19));
        assertEquals(OptionalInt.empty(), InnateWheelPaging.indexOnPage(18, 0, 19));
        assertEquals(OptionalInt.empty(), InnateWheelPaging.indexOnPage(0, 0, 0));
    }
}
