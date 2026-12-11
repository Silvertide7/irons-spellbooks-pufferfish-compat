package net.silvertide.irons_spellbooks_pufferfish_compat.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.util.Mth;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.ClientInnateState;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.ClientConfig;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.InnateHudDisplay;
import net.silvertide.irons_spellbooks_pufferfish_compat.spells.SpellLookup;

import java.util.Optional;

public final class InnateSelectedSpellOverlay implements LayeredDraw.Layer {
    public static final InnateSelectedSpellOverlay INSTANCE = new InnateSelectedSpellOverlay();

    private static final int CONTEXTUAL_REVEAL_TICKS = 80;
    private static final float FADE_OUT_DURATION_TICKS = 20f;
    private static final float OPAQUE = 1f;

    private static final int SPRITE_SIZE = 22;
    private static final int ICON_INNER_OFFSET = 3;
    private static final int ICON_SIZE = 16;
    private static final int SLOT_BORDER_U = 66;
    private static final int SLOT_BORDER_V = 84;
    private static final int SELECTED_OUTLINE_U = 0;
    private static final int SELECTED_OUTLINE_V = 84;

    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int OFFHAND_SLOT_WIDTH = 29;
    private static final int HOTBAR_PIXEL_HEIGHT = 22;
    private static final int GAP_FROM_OFFHAND_SLOT = 2;

    private int contextualRevealTicksRemaining;

    private InnateSelectedSpellOverlay() {}

    public static void reveal() {
        revealForAtLeast(CONTEXTUAL_REVEAL_TICKS);
    }

    public static void revealForAtLeast(int ticks) {
        INSTANCE.contextualRevealTicksRemaining = Math.max(INSTANCE.contextualRevealTicksRemaining, ticks);
    }

    public static void tickContextualReveal() {
        if (INSTANCE.contextualRevealTicksRemaining > 0) INSTANCE.contextualRevealTicksRemaining--;
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.player.isSpectator()) return;

        float alpha = alphaFor(ClientConfig.SELECTED_SPELL_DISPLAY.get());
        if (alpha <= 0f) return;

        Optional<AbstractSpell> selectedSpell = ClientInnateState.selectedGrant()
                .flatMap(grant -> SpellLookup.resolve(grant.spell()));
        if (selectedSpell.isEmpty()) return;

        int offhandSlotLeftEdge = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH - OFFHAND_SLOT_WIDTH;
        int x = offhandSlotLeftEdge - SPRITE_SIZE - GAP_FROM_OFFHAND_SLOT + ClientConfig.SELECTED_SPELL_X_OFFSET.get();
        int y = graphics.guiHeight() - HOTBAR_PIXEL_HEIGHT + ClientConfig.SELECTED_SPELL_Y_OFFSET.get();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(OPAQUE, OPAQUE, OPAQUE, alpha);
        graphics.blit(InnateHudLayers.ICON_ATLAS, x, y, SLOT_BORDER_U, SLOT_BORDER_V, SPRITE_SIZE, SPRITE_SIZE);
        graphics.blit(selectedSpell.get().getSpellIconResource(),
                x + ICON_INNER_OFFSET, y + ICON_INNER_OFFSET,
                0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        graphics.blit(InnateHudLayers.ICON_ATLAS, x, y, SELECTED_OUTLINE_U, SELECTED_OUTLINE_V, SPRITE_SIZE, SPRITE_SIZE);
        graphics.setColor(OPAQUE, OPAQUE, OPAQUE, OPAQUE);
        RenderSystem.disableBlend();
    }

    private float alphaFor(InnateHudDisplay displayMode) {
        return switch (displayMode) {
            case ALWAYS -> OPAQUE;
            case CONTEXTUAL -> Mth.clamp(contextualRevealTicksRemaining / FADE_OUT_DURATION_TICKS, 0f, OPAQUE);
            case NEVER -> 0f;
        };
    }
}
