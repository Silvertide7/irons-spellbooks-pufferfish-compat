package net.silvertide.irons_spellbooks_pufferfish_compat.requirement;

import net.minecraft.resources.ResourceLocation;
import net.silvertide.irons_spellbooks_pufferfish_compat.dev.DevDatapackFiles;
import net.silvertide.irons_spellbooks_pufferfish_compat.skills.SkillKey;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DevDatapackRequirementsTest {
    private static final ResourceLocation TEST_MAGE = ResourceLocation.parse("compat_dev:test_mage");
    private static final int DISTINCT_GATED_SPELLS = 8;

    private static ResourceLocation spell(String path) {
        return ResourceLocation.fromNamespaceAndPath("irons_spellbooks", path);
    }

    @Test
    void devDatapackRulesParseToTheDocumentedGates() {
        Map<ResourceLocation, Set<SkillKey>> requiredSkillsBySpell =
                SpellSkillRequirements.parseAll(DevDatapackFiles.jsonFilesUnder("spell_skill_requirements"));

        assertEquals(
                Set.of(new SkillKey(TEST_MAGE, "pyromancy_gate"), new SkillKey(TEST_MAGE, "arcane_focus")),
                requiredSkillsBySpell.get(spell("fire_breath")));
        assertEquals(Set.of(new SkillKey(TEST_MAGE, "pyromancy_gate")), requiredSkillsBySpell.get(spell("fireball")));
        assertEquals(Set.of(new SkillKey(TEST_MAGE, "typo_skill")), requiredSkillsBySpell.get(spell("blight")));
        assertFalse(requiredSkillsBySpell.containsKey(spell("blood_slash")));
        assertEquals(DISTINCT_GATED_SPELLS, requiredSkillsBySpell.size());
    }
}
