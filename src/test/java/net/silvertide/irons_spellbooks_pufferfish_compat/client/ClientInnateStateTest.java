package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import net.minecraft.resources.ResourceLocation;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientInnateStateTest {
    private static final InnateSpellGrant FIREBALL = new InnateSpellGrant(
            ResourceLocation.parse("irons_spellbooks:fireball"), 1);
    private static final InnateSpellGrant ICEBALL = new InnateSpellGrant(
            ResourceLocation.parse("irons_spellbooks:iceball"), 1);
    private static final InnateSpellGrant LIGHTNING = new InnateSpellGrant(
            ResourceLocation.parse("irons_spellbooks:lightning_bolt"), 1);

    @BeforeEach
    void resetClientState() {
        ClientInnateState.replacePool(List.of());
    }

    @Test
    void cycleNextWrapsAroundToZero() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        ClientInnateState.selectSpell(LIGHTNING.spell());
        ClientInnateState.cycleNext();
        assertEquals(0, ClientInnateState.selectedIndex());
    }

    @Test
    void cyclePreviousWrapsAroundFromZeroToEnd() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        ClientInnateState.selectSpell(FIREBALL.spell());
        ClientInnateState.cyclePrevious();
        assertEquals(2, ClientInnateState.selectedIndex());
    }

    @Test
    void cycleIsNoopWithSingleSpell() {
        ClientInnateState.replacePool(List.of(FIREBALL));
        ClientInnateState.cycleNext();
        assertEquals(0, ClientInnateState.selectedIndex());
        ClientInnateState.cyclePrevious();
        assertEquals(0, ClientInnateState.selectedIndex());
    }

    @Test
    void replacePoolFallsBackToZeroWhenSelectedSpellRemoved() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        ClientInnateState.selectSpell(LIGHTNING.spell());
        ClientInnateState.replacePool(List.of(FIREBALL));
        assertEquals(0, ClientInnateState.selectedIndex());
    }

    @Test
    void replacePoolPreservesSelectedSpellWhenStillPresent() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        ClientInnateState.selectSpell(ICEBALL.spell());
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        assertEquals(ICEBALL, ClientInnateState.selectedGrant().orElseThrow());
    }

    @Test
    void replacePoolFollowsSelectedSpellWhenAnotherSpellRemovedAhead() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        ClientInnateState.selectSpell(LIGHTNING.spell());
        ClientInnateState.replacePool(List.of(FIREBALL, LIGHTNING));
        assertEquals(LIGHTNING, ClientInnateState.selectedGrant().orElseThrow());
        assertEquals(1, ClientInnateState.selectedIndex());
    }

    @Test
    void replacePoolDoesNotSilentlySwapToDifferentSpellAtSameIndex() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL, LIGHTNING));
        ClientInnateState.selectSpell(ICEBALL.spell());
        ClientInnateState.replacePool(List.of(FIREBALL, LIGHTNING));
        assertEquals(FIREBALL, ClientInnateState.selectedGrant().orElseThrow());
    }

    @Test
    void replacePoolResetsToZeroWhenPoolBecomesEmpty() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL));
        ClientInnateState.selectSpell(ICEBALL.spell());
        ClientInnateState.replacePool(List.of());
        assertEquals(0, ClientInnateState.selectedIndex());
    }

    @Test
    void selectedGrantReturnsCurrentSelection() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL));
        ClientInnateState.selectSpell(ICEBALL.spell());
        Optional<InnateSpellGrant> selected = ClientInnateState.selectedGrant();
        assertTrue(selected.isPresent());
        assertEquals(ICEBALL, selected.get());
    }

    @Test
    void selectedGrantIsEmptyWhenPoolIsEmpty() {
        ClientInnateState.replacePool(List.of());
        assertFalse(ClientInnateState.selectedGrant().isPresent());
    }

    @Test
    void selectSpellIgnoresSpellsOutsideThePool() {
        ClientInnateState.replacePool(List.of(FIREBALL, ICEBALL));
        ClientInnateState.selectSpell(ICEBALL.spell());
        ClientInnateState.selectSpell(LIGHTNING.spell());
        assertEquals(ICEBALL, ClientInnateState.selectedGrant().orElseThrow());
    }
}
