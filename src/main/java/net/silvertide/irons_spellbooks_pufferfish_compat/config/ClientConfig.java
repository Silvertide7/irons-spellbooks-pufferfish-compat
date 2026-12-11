package net.silvertide.irons_spellbooks_pufferfish_compat.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Collections;
import java.util.List;

public final class ClientConfig {
    public static final int INNATE_SLOT_COUNT = 9;

    public static final String EMPTY_INNATE_SLOT = "";
    private static final double MIN_WHEEL_SIZE_MULTIPLIER = 0.1;
    private static final double MAX_WHEEL_SIZE_MULTIPLIER = 10.0;

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.EnumValue<InnateHudDisplay> SELECTED_SPELL_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> SELECTED_SPELL_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> SELECTED_SPELL_Y_OFFSET;

    public static final ModConfigSpec.BooleanValue WHEEL_IGNORES_GUI_SCALE;
    public static final ModConfigSpec.DoubleValue WHEEL_SIZE_MULTIPLIER;

    public static final ModConfigSpec.ConfigValue<List<? extends String>> SLOT_SPELLS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("SelectedInnateSpell");
        builder.comment("How the selected-innate-spell badge appears. ALWAYS = persistent; CONTEXTUAL = fades in on change/cast then fades out; NEVER = hidden.");
        SELECTED_SPELL_DISPLAY = builder.defineEnum("display", InnateHudDisplay.ALWAYS);
        builder.comment("Pixel offset from the default position (just left of the offhand slot, aligned with the hotbar).");
        SELECTED_SPELL_X_OFFSET = builder.define("xOffset", 0);
        SELECTED_SPELL_Y_OFFSET = builder.define("yOffset", 0);
        builder.pop();

        builder.push("InnateWheel");
        builder.comment("If true, the spell wheel size ignores the GUI scale option.");
        WHEEL_IGNORES_GUI_SCALE = builder.define("ignoreGuiScale", false);
        builder.comment("If ignoreGuiScale is enabled, apply this multiplier to the wheel's size.");
        WHEEL_SIZE_MULTIPLIER = builder.defineInRange("ignoreGuiScaleSizeMultiplier",
                1.0, MIN_WHEEL_SIZE_MULTIPLIER, MAX_WHEEL_SIZE_MULTIPLIER);
        builder.pop();

        builder.push("InnateSlots");
        builder.comment("Spell id bound to each 'Cast innate slot N' key, in slot order; \"\" = empty. Assign in game: open the wheel, hover a spell, press hotbar key 1-9.");
        SLOT_SPELLS = builder.defineListAllowEmpty("slotSpells",
                Collections.nCopies(INNATE_SLOT_COUNT, EMPTY_INNATE_SLOT),
                () -> EMPTY_INNATE_SLOT,
                element -> element instanceof String);
        builder.pop();

        SPEC = builder.build();
    }

    private ClientConfig() {}
}
