package io.github.connerkward.wagonwear;

import io.github.connerkward.wagonwear.client.ClientBroken;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells tracking clients whether a wagon is broken down, so they can draw it that way. Server -> client only. */
public final class WagonWearNet {
    private static final String PROTOCOL = "1";

    private WagonWearNet() {}

    static void register(RegisterPayloadHandlersEvent ev) {
        // optional(): a client without the mod's channel can still join (it just never sees the broken-down look).
        ev.registrar(PROTOCOL).optional().playToClient(BrokenPacket.TYPE, BrokenPacket.STREAM_CODEC,
                // Only ever runs on the client. ClientBroken is a plain id set with no client-class imports.
                (msg, ctx) -> ctx.enqueueWork(() -> ClientBroken.set(msg.entityId(), msg.broken())));
    }

    /** To everyone tracking the wagon. */
    static void broadcast(Entity wagon, boolean broken) {
        PacketDistributor.sendToPlayersTrackingEntity(wagon, new BrokenPacket(wagon.getId(), broken));
    }

    /** To one player who just started tracking the wagon. */
    static void sendTo(ServerPlayer player, Entity wagon, boolean broken) {
        PacketDistributor.sendToPlayer(player, new BrokenPacket(wagon.getId(), broken));
    }

    record BrokenPacket(int entityId, boolean broken) implements CustomPacketPayload {
        static final Type<BrokenPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(WagonWearMod.MODID, "broken"));
        static final StreamCodec<ByteBuf, BrokenPacket> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, BrokenPacket::entityId,
                ByteBufCodecs.BOOL, BrokenPacket::broken,
                BrokenPacket::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
