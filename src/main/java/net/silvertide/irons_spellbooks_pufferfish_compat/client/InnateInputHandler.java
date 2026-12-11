package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.irons_spellbooks_pufferfish_compat.IronsSpellbooksPufferfishCompat;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.hud.InnateSelectedSpellOverlay;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.hud.InnateSpellWheelOverlay;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.ClientConfig;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrant;
import net.silvertide.irons_spellbooks_pufferfish_compat.network.CastInnatePayload;
import net.silvertide.irons_spellbooks_pufferfish_compat.spells.SpellLookup;

import java.util.List;
import java.util.stream.Stream;

@EventBusSubscriber(modid = IronsSpellbooksPufferfishCompat.MODID, value = Dist.CLIENT)
public final class InnateInputHandler {
    private static final String MESSAGE_TRANSLATION_PREFIX = "message." + IronsSpellbooksPufferfishCompat.MODID + ".";
    private static final int REVEAL_TICKS_AFTER_SCROLL_MODIFIER_RELEASE = 40;
    private static final InnateSpellWheelOverlay WHEEL = InnateSpellWheelOverlay.INSTANCE;

    private static final PressEdgeDetector castKey = new PressEdgeDetector();
    private static final PressEdgeDetector toggleWheelKey = new PressEdgeDetector();
    private static final List<PressEdgeDetector> castSlotKeys = newDetectorPerSlot();
    private static final List<PressEdgeDetector> hotbarKeys = newDetectorPerSlot();
    private static boolean wasOpenWheelKeyDown = false;

    private InnateInputHandler() {}

    @SubscribeEvent
    static void onClientTickStart(ClientTickEvent.Pre event) {
        WHEEL.closeIfInterrupted();
        Player player = Minecraft.getInstance().player;
        if (player != null) handleHotbarKeysForInnateSlots(player);
    }

    @SubscribeEvent
    static void onClientTickEnd(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) return;

        castSelectedSpellIfCastKeyPressed();
        castSlotSpellsIfSlotKeysPressed();
        openOrCloseWheelWithHoldKey();
        toggleWheelIfToggleKeyPressed();
        keepBadgeRevealedWhileScrollModifierHeld();
        InnateSelectedSpellOverlay.tickContextualReveal();
    }

    @SubscribeEvent
    static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (Minecraft.getInstance().player == null) return;
        double verticalScroll = event.getScrollDeltaY();
        boolean scrolledUp = verticalScroll > 0;

        if (WHEEL.isActive()) {
            if (verticalScroll != 0) WHEEL.turnPage(scrolledUp ? -1 : 1);
            event.setCanceled(true);
        } else if (verticalScroll != 0
                && InnateKeybinds.SCROLL_CYCLE_MODIFIER.isDown() && !ClientInnateState.pool().isEmpty()) {
            if (scrolledUp) {
                ClientInnateState.cyclePrevious();
            } else {
                ClientInnateState.cycleNext();
            }
            InnateSelectedSpellOverlay.reveal();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        WHEEL.closeWithoutSelecting();
        ClientInnateState.replacePool(List.of());
        wasOpenWheelKeyDown = false;
        castKey.reset();
        toggleWheelKey.reset();
        castSlotKeys.forEach(PressEdgeDetector::reset);
        hotbarKeys.forEach(PressEdgeDetector::reset);
    }

    private static void handleHotbarKeysForInnateSlots(Player player) {
        KeyMapping[] vanillaHotbarKeys = Minecraft.getInstance().options.keyHotbarSlots;
        boolean isWheelOpen = WHEEL.isActive();
        boolean isHotbarCastModifierDown = InnateKeybinds.HOTBAR_CAST_MODIFIER.isDown() && !player.isSpectator();
        for (int slot = 0; slot < ClientConfig.INNATE_SLOT_COUNT; slot++) {
            PressEdgeDetector hotbarKey = hotbarKeys.get(slot);
            if (!isWheelOpen && !isHotbarCastModifierDown) {
                hotbarKey.trackWithoutConsumingClicks(vanillaHotbarKeys[slot]);
                continue;
            }
            if (!hotbarKey.consumeClicksAndCheckJustPressed(vanillaHotbarKeys[slot])) continue;
            if (isWheelOpen) {
                int pressedSlot = slot;
                WHEEL.hoveredSpellId().ifPresent(spellId -> toggleSlotAssignment(player, pressedSlot, spellId));
            } else {
                castSpellInSlot(slot);
            }
        }
    }

    private static void toggleSlotAssignment(Player player, int slot, ResourceLocation spellId) {
        boolean isNowBound = InnateSlotAssignments.toggleSpellInSlot(slot, spellId);
        Component spellName = SpellLookup.resolve(spellId)
                .<Component>map(spell -> spell.getDisplayName(player))
                .orElse(Component.literal(spellId.toString()));
        String messageKey = MESSAGE_TRANSLATION_PREFIX + (isNowBound ? "slot_bound" : "slot_cleared");
        player.displayClientMessage(Component.translatable(messageKey, spellName, slot + 1), true);
    }

    private static void castSelectedSpellIfCastKeyPressed() {
        if (!castKey.consumeClicksAndCheckJustPressed(InnateKeybinds.CAST_INNATE)) return;
        ClientInnateState.selectedGrant().map(InnateSpellGrant::spell).ifPresent(InnateInputHandler::requestCast);
    }

    private static void castSlotSpellsIfSlotKeysPressed() {
        for (int slot = 0; slot < ClientConfig.INNATE_SLOT_COUNT; slot++) {
            boolean wasJustPressed = castSlotKeys.get(slot).consumeClicksAndCheckJustPressed(InnateKeybinds.CAST_SLOTS.get(slot));
            if (!wasJustPressed || WHEEL.isActive()) continue;
            castSpellInSlot(slot);
        }
    }

    private static void castSpellInSlot(int slot) {
        InnateSlotAssignments.spellInSlot(slot)
                .filter(ClientInnateState::containsSpell)
                .ifPresent(InnateInputHandler::requestCast);
    }

    private static void requestCast(ResourceLocation spellId) {
        PacketDistributor.sendToServer(new CastInnatePayload(spellId));
        InnateSelectedSpellOverlay.reveal();
    }

    private static void openOrCloseWheelWithHoldKey() {
        boolean isOpenWheelKeyDown = InnateKeybinds.OPEN_WHEEL.isDown();
        if (isOpenWheelKeyDown && !wasOpenWheelKeyDown) {
            WHEEL.open();
        } else if (!isOpenWheelKeyDown && wasOpenWheelKeyDown && WHEEL.isActive()) {
            WHEEL.closeAndSelectHoveredSpell();
        }
        wasOpenWheelKeyDown = isOpenWheelKeyDown;
    }

    private static void toggleWheelIfToggleKeyPressed() {
        if (!toggleWheelKey.consumeClicksAndCheckJustPressed(InnateKeybinds.TOGGLE_WHEEL)) return;
        if (WHEEL.isActive()) {
            WHEEL.closeAndSelectHoveredSpell();
        } else {
            WHEEL.open();
        }
    }

    private static void keepBadgeRevealedWhileScrollModifierHeld() {
        if (InnateKeybinds.SCROLL_CYCLE_MODIFIER.isDown()) {
            InnateSelectedSpellOverlay.revealForAtLeast(REVEAL_TICKS_AFTER_SCROLL_MODIFIER_RELEASE);
        }
    }

    private static List<PressEdgeDetector> newDetectorPerSlot() {
        return Stream.generate(PressEdgeDetector::new).limit(ClientConfig.INNATE_SLOT_COUNT).toList();
    }
}
