package dev.ninerealms;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class Network {
    public static int clientEnergy = 100;
    public static int clientStorm = 0;
    public static int clientXp = 0, clientKills = 0;

    public record Stats(int xp, int kills) implements CustomPacketPayload {
        public static final Type<Stats> TYPE = new Type<>(NineRealms.rl("stats"));
        public static final StreamCodec<ByteBuf, Stats> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Stats::xp, ByteBufCodecs.VAR_INT, Stats::kills, Stats::new);
        @Override public Type<Stats> type() { return TYPE; }
    }

    public record Storm(int ticks) implements CustomPacketPayload {
        public static final Type<Storm> TYPE = new Type<>(NineRealms.rl("storm"));
        public static final StreamCodec<ByteBuf, Storm> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Storm::ticks, Storm::new);
        @Override public Type<Storm> type() { return TYPE; }
    }

    public record Action(int id) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(NineRealms.rl("action"));
        public static final StreamCodec<ByteBuf, Action> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::id, Action::new);
        @Override public Type<Action> type() { return TYPE; }
    }

    public record Energy(int value) implements CustomPacketPayload {
        public static final Type<Energy> TYPE = new Type<>(NineRealms.rl("energy"));
        public static final StreamCodec<ByteBuf, Energy> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Energy::value, Energy::new);
        @Override public Type<Energy> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("1");
        r.playToServer(Action.TYPE, Action.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer p) Powers.act(p, msg.id());
        });
        r.playToClient(Stats.TYPE, Stats.CODEC, (msg, ctx) -> { clientXp = msg.xp(); clientKills = msg.kills(); });
        r.playToClient(Storm.TYPE, Storm.CODEC, (msg, ctx) -> clientStorm = msg.ticks());
        r.playToClient(Energy.TYPE, Energy.CODEC, (msg, ctx) -> clientEnergy = msg.value());
    }
}
