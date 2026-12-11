package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.silvertide.irons_spellbooks_pufferfish_compat.IronsSpellbooksPufferfishCompat;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.ClientConfig;

import java.util.List;
import java.util.stream.IntStream;

@EventBusSubscriber(modid = IronsSpellbooksPufferfishCompat.MODID, value = Dist.CLIENT)
public final class InnateKeybinds {
    private static final String KEYBIND_CATEGORY = "key.categories." + IronsSpellbooksPufferfishCompat.MODID;
    private static final int UNBOUND = InputConstants.UNKNOWN.getValue();

    public static final KeyMapping OPEN_WHEEL = inGameKey("open_wheel", InputConstants.KEY_C);
    public static final KeyMapping TOGGLE_WHEEL = inGameKey("toggle_wheel", UNBOUND);
    public static final KeyMapping CAST_INNATE = inGameKey("cast_innate", InputConstants.KEY_X);
    public static final KeyMapping SCROLL_CYCLE_MODIFIER = inGameKey("scroll_cycle_modifier", InputConstants.KEY_Z);
    public static final List<KeyMapping> CAST_SLOTS = IntStream.rangeClosed(1, ClientConfig.INNATE_SLOT_COUNT)
            .mapToObj(slotNumber -> inGameKey("cast_slot_" + slotNumber, UNBOUND))
            .toList();
    public static final KeyMapping HOTBAR_CAST_MODIFIER = inGameKey("hotbar_cast_modifier", UNBOUND);

    private InnateKeybinds() {}

    @SubscribeEvent
    static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_WHEEL);
        event.register(TOGGLE_WHEEL);
        event.register(CAST_INNATE);
        event.register(SCROLL_CYCLE_MODIFIER);
        CAST_SLOTS.forEach(event::register);
        event.register(HOTBAR_CAST_MODIFIER);
    }

    private static KeyMapping inGameKey(String name, int defaultKeyCode) {
        return new KeyMapping(
                "key." + IronsSpellbooksPufferfishCompat.MODID + "." + name,
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                defaultKeyCode,
                KEYBIND_CATEGORY);
    }
}
