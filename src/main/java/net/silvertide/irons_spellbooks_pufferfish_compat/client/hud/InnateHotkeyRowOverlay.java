package net.silvertide.irons_spellbooks_pufferfish_compat.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.ClientInnateState;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.InnateKeybinds;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.InnateSlotAssignments;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.ClientConfig;
import net.silvertide.irons_spellbooks_pufferfish_compat.spells.SpellLookup;

import java.util.Optional;

public final class InnateHotkeyRowOverlay implements LayeredDraw.Layer {
    public static final InnateHotkeyRowOverlay INSTANCE = new InnateHotkeyRowOverlay();

    private static final int SCREEN_MARGIN = 4;
    private static final int TILE_SIZE = 22;
    private static final int GAP_BETWEEN_TILES = 2;
    private static final int ICON_INNER_OFFSET = 3;
    private static final int ICON_SIZE = 16;
    private static final int SLOT_BORDER_U = 66;
    private static final int SLOT_BORDER_V = 84;
    private static final int SLOT_NUMBER_INSET = 6;
    private static final int SLOT_NUMBER_COLOR = 0xFFFF55;

    private InnateHotkeyRowOverlay() {}

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.player.isSpectator()) return;
        if (!InnateKeybinds.INNATE_MODIFIER.isDown() || InnateSpellWheelOverlay.INSTANCE.isActive()) return;
        if (minecraft.getDebugOverlay().showDebugScreen()) return;

        Font font = minecraft.font;
        int x = SCREEN_MARGIN;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int slot = 0; slot < ClientConfig.INNATE_SLOT_COUNT; slot++) {
            Optional<AbstractSpell> castableSpell = InnateSlotAssignments.spellInSlot(slot)
                    .filter(ClientInnateState::containsSpell)
                    .flatMap(SpellLookup::resolve);
            if (castableSpell.isEmpty()) continue;
            renderTile(graphics, font, x, SCREEN_MARGIN, castableSpell.get(), slot + 1);
            x += TILE_SIZE + GAP_BETWEEN_TILES;
        }
        RenderSystem.disableBlend();
    }

    private static void renderTile(GuiGraphics graphics, Font font, int x, int y, AbstractSpell spell, int slotNumber) {
        graphics.blit(InnateHudLayers.ICON_ATLAS, x, y, SLOT_BORDER_U, SLOT_BORDER_V, TILE_SIZE, TILE_SIZE);
        graphics.blit(spell.getSpellIconResource(),
                x + ICON_INNER_OFFSET, y + ICON_INNER_OFFSET,
                0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        graphics.drawString(font, String.valueOf(slotNumber),
                x + TILE_SIZE - SLOT_NUMBER_INSET, y + TILE_SIZE - font.lineHeight,
                SLOT_NUMBER_COLOR, true);
    }
}
