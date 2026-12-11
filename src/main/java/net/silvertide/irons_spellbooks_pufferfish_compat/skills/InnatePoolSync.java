package net.silvertide.irons_spellbooks_pufferfish_compat.skills;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.puffish.skillsmod.api.SkillsAPI;
import net.silvertide.irons_spellbooks_pufferfish_compat.IronsSpellbooksPufferfishCompat;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnatePool;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrant;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrants;
import net.silvertide.irons_spellbooks_pufferfish_compat.network.InnatePoolPayload;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = IronsSpellbooksPufferfishCompat.MODID)
public final class InnatePoolSync {
    private static final Map<UUID, List<InnateSpellGrant>> lastSentPoolByPlayer = new HashMap<>();

    private InnatePoolSync() {}

    public static void registerSkillChangeListeners(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SkillsAPI.registerSkillUnlockEvent(InnatePoolSync::onSkillChanged);
            SkillsAPI.registerSkillLockEvent(InnatePoolSync::onSkillChanged);
        });
    }

    private static void onSkillChanged(ServerPlayer player, ResourceLocation category, String skill) {
        if (InnateSpellGrants.INSTANCE.grantsBySkill().containsKey(new SkillKey(category, skill))) {
            sendPoolIfChanged(player);
        }
    }

    @SubscribeEvent
    static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(InnatePoolSync::sendPoolIfChanged);
    }

    @SubscribeEvent
    static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendPoolIfChanged(player);
    }

    @SubscribeEvent
    static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        lastSentPoolByPlayer.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onServerStopping(ServerStoppingEvent event) {
        lastSentPoolByPlayer.clear();
    }

    private static void sendPoolIfChanged(ServerPlayer player) {
        if (player.connection == null) return;
        List<InnateSpellGrant> currentPool = InnatePool.currentPool(player);
        List<InnateSpellGrant> lastSentPool = lastSentPoolByPlayer.put(player.getUUID(), currentPool);
        if (!currentPool.equals(lastSentPool)) {
            PacketDistributor.sendToPlayer(player, new InnatePoolPayload(currentPool));
        }
    }
}
