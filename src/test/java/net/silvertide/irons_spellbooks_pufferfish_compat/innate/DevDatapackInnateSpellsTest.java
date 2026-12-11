package net.silvertide.irons_spellbooks_pufferfish_compat.innate;

import net.minecraft.resources.ResourceLocation;
import net.silvertide.irons_spellbooks_pufferfish_compat.dev.DevDatapackFiles;
import net.silvertide.irons_spellbooks_pufferfish_compat.skills.SkillKey;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DevDatapackInnateSpellsTest {
    private static final ResourceLocation TEST_MAGE = ResourceLocation.parse("compat_dev:test_mage");
    private static final int PARSEABLE_GRANT_FILES = 15;
    private static final int DISTINCT_SPELLS_BEFORE_RELOAD_DROPS_THE_UNKNOWN_ONE = 14;
    private static final int HIGHEST_FIREBOLT_LEVEL = 3;

    @Test
    void devDatapackGrantsParseAndDedupeBySpell() {
        Map<SkillKey, InnateSpellGrant> grantsBySkill =
                InnateSpellGrants.parseAll(DevDatapackFiles.jsonFilesUnder("innate_spells"));

        assertFalse(grantsBySkill.containsKey(new SkillKey(TEST_MAGE, "innate_hub")));
        assertEquals(PARSEABLE_GRANT_FILES, grantsBySkill.size());

        List<InnateSpellGrant> poolWithEverythingUnlocked = InnatePool.compose(grantsBySkill, skill -> true);
        InnateSpellGrant firebolt = poolWithEverythingUnlocked.stream()
                .filter(grant -> grant.spell().getPath().equals("firebolt"))
                .findFirst()
                .orElseThrow();

        assertEquals(HIGHEST_FIREBOLT_LEVEL, firebolt.level());
        assertEquals(DISTINCT_SPELLS_BEFORE_RELOAD_DROPS_THE_UNKNOWN_ONE, poolWithEverythingUnlocked.size());
    }
}
