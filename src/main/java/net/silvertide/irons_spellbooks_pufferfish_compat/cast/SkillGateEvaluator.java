package net.silvertide.irons_spellbooks_pufferfish_compat.cast;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.silvertide.irons_spellbooks_pufferfish_compat.requirement.SpellSkillRequirements;
import net.silvertide.irons_spellbooks_pufferfish_compat.skills.PuffishSkillsLookup;

public final class SkillGateEvaluator {
    private SkillGateEvaluator() {}

    public static void cancelIfMissingRequiredSkill(
            ICancellableEvent event,
            ServerPlayer player,
            ResourceLocation spellId,
            String denialTranslationKey
    ) {
        boolean isMissingRequiredSkill = SpellSkillRequirements.INSTANCE.requiredSkillsFor(spellId).stream()
                .anyMatch(requiredSkill -> !PuffishSkillsLookup.hasUnlocked(player, requiredSkill));
        if (!isMissingRequiredSkill) return;

        event.setCanceled(true);
        player.displayClientMessage(Component.translatable(denialTranslationKey), true);
    }
}
