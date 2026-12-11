package net.silvertide.irons_spellbooks_pufferfish_compat.cast;

import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnatePool;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrant;
import net.silvertide.irons_spellbooks_pufferfish_compat.spells.SpellLookup;

public final class InnateSpellCaster {
    private static final String INNATE_CASTING_EQUIPMENT_SLOT = "innate";
    private static final CastSource INNATE_CAST_SOURCE = CastSource.SPELLBOOK;
    private static final boolean TRIGGER_COOLDOWN = true;

    private InnateSpellCaster() {}

    public static void castIfGranted(ServerPlayer player, ResourceLocation requestedSpellId) {
        if (player.isSpectator() || !player.isAlive()) return;
        InnatePool.currentGrantFor(player, requestedSpellId).ifPresent(grant -> cast(player, grant));
    }

    private static void cast(ServerPlayer player, InnateSpellGrant grant) {
        SpellLookup.resolve(grant.spell()).ifPresent(spell -> spell.attemptInitiateCast(
                ItemStack.EMPTY,
                SpellLookup.castableLevel(spell, grant.level()),
                player.serverLevel(),
                player,
                INNATE_CAST_SOURCE,
                TRIGGER_COOLDOWN,
                INNATE_CASTING_EQUIPMENT_SLOT));
    }
}
