package net.silvertide.irons_spellbooks_pufferfish_compat.skills;

import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.Skill;
import net.puffish.skillsmod.api.SkillsAPI;
import net.silvertide.irons_spellbooks_pufferfish_compat.IronsSpellbooksPufferfishCompat;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PuffishSkillsLookup {
    private static final Set<SkillKey> unknownSkillsAlreadyWarnedAbout = ConcurrentHashMap.newKeySet();

    private PuffishSkillsLookup() {}

    public static boolean hasUnlocked(ServerPlayer player, SkillKey skillKey) {
        Optional<Skill> skill = SkillsAPI.getCategory(skillKey.category())
                .flatMap(category -> category.getSkill(skillKey.skill()));
        if (skill.isEmpty()) {
            warnOnceAboutUnknownSkill(skillKey);
            return false;
        }
        return skill.get().getState(player) == Skill.State.UNLOCKED;
    }

    public static void forgetUnknownSkillWarnings() {
        unknownSkillsAlreadyWarnedAbout.clear();
    }

    private static void warnOnceAboutUnknownSkill(SkillKey skillKey) {
        if (unknownSkillsAlreadyWarnedAbout.add(skillKey)) {
            IronsSpellbooksPufferfishCompat.LOGGER.warn(
                    "Datapack references unknown Pufferfish skill '{}'; treating it as locked", skillKey);
        }
    }
}
