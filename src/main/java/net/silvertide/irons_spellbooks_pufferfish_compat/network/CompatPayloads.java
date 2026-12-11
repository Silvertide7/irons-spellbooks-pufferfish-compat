package net.silvertide.irons_spellbooks_pufferfish_compat.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.silvertide.irons_spellbooks_pufferfish_compat.IronsSpellbooksPufferfishCompat;
import net.silvertide.irons_spellbooks_pufferfish_compat.cast.InnateSpellCaster;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.InnatePayloadHandler;

@EventBusSubscriber(modid = IronsSpellbooksPufferfishCompat.MODID)
public final class CompatPayloads {
    private static final String PROTOCOL_VERSION = "2";

    private CompatPayloads() {}

    @SubscribeEvent
    static void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(
                CastInnatePayload.TYPE,
                CastInnatePayload.STREAM_CODEC,
                CompatPayloads::onServerReceiveCastInnate);
        registrar.playToClient(
                InnatePoolPayload.TYPE,
                InnatePoolPayload.STREAM_CODEC,
                CompatPayloads::onClientReceiveInnatePool);
    }

    private static void onServerReceiveCastInnate(CastInnatePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer serverPlayer) {
            InnateSpellCaster.castIfGranted(serverPlayer, payload.spellId());
        }
    }

    private static void onClientReceiveInnatePool(InnatePoolPayload payload, IPayloadContext context) {
        InnatePayloadHandler.onInnatePool(payload);
    }
}
