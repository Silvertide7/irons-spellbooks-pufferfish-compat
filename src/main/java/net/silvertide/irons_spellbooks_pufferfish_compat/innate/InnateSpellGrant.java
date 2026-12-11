package net.silvertide.irons_spellbooks_pufferfish_compat.innate;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record InnateSpellGrant(ResourceLocation spell, int level) {
    public static final int DEFAULT_LEVEL = 1;
    public static final int MIN_LEVEL = 1;

    public static final StreamCodec<ByteBuf, InnateSpellGrant> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, InnateSpellGrant::spell,
            ByteBufCodecs.VAR_INT, InnateSpellGrant::level,
            InnateSpellGrant::new);
}
