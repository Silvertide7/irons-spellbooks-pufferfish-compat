package net.silvertide.irons_spellbooks_pufferfish_compat.innate;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.silvertide.irons_spellbooks_pufferfish_compat.skills.PuffishSkillsLookup;
import net.silvertide.irons_spellbooks_pufferfish_compat.skills.SkillKey;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public final class InnatePool {
    private InnatePool() {}

    public static List<InnateSpellGrant> currentPool(ServerPlayer player) {
        return compose(
                InnateSpellGrants.INSTANCE.grantsBySkill(),
                skill -> PuffishSkillsLookup.hasUnlocked(player, skill));
    }

    public static Optional<InnateSpellGrant> currentGrantFor(ServerPlayer player, ResourceLocation spellId) {
        return InnateSpellGrants.INSTANCE.grantsBySkill().entrySet().stream()
                .filter(grantBySkill -> grantBySkill.getValue().spell().equals(spellId))
                .filter(grantBySkill -> PuffishSkillsLookup.hasUnlocked(player, grantBySkill.getKey()))
                .map(Map.Entry::getValue)
                .max(Comparator.comparingInt(InnateSpellGrant::level));
    }

    static List<InnateSpellGrant> compose(Map<SkillKey, InnateSpellGrant> grantsBySkill, Predicate<SkillKey> isUnlocked) {
        Map<ResourceLocation, InnateSpellGrant> highestGrantBySpell = new HashMap<>();
        grantsBySkill.forEach((skill, grant) -> {
            if (isUnlocked.test(skill)) {
                highestGrantBySpell.merge(grant.spell(), grant, InnatePool::higherLevelOf);
            }
        });
        return highestGrantBySpell.values().stream()
                .sorted(Comparator.comparing(grant -> grant.spell().toString()))
                .toList();
    }

    private static InnateSpellGrant higherLevelOf(InnateSpellGrant first, InnateSpellGrant second) {
        return second.level() > first.level() ? second : first;
    }
}
