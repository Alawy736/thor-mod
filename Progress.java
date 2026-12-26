package dev.ninerealms;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Experience and level, kept through death. Level = 1 + xp / 100, up to 30. */
public final class Progress {
    private static CompoundTag data(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int level(ServerPlayer p) { return Math.min(30, 1 + data(p).getInt("nr_xp") / 100); }

    /** Damage multiplier: +4% per level. */
    public static float power(ServerPlayer p) { return 1f + 0.04f * (level(p) - 1); }

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Network.Stats(data(p).getInt("nr_xp"), data(p).getInt("nr_kills")));
    }

    public static void kill(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Enemy) || !(event.getSource().getEntity() instanceof ServerPlayer p)
                || !Powers.isThor(p)) return;
        int before = level(p);
        CompoundTag t = data(p);
        int kills = t.getInt("nr_kills") + 1;
        int gain = 15 + (int) (event.getEntity().getMaxHealth() / 4) + (kills % 10 == 0 ? 100 : 0);
        t.putInt("nr_kills", kills);
        t.putInt("nr_xp", t.getInt("nr_xp") + gain);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, t);
        if (level(p) > before) {
            p.displayClientMessage(Component.literal("ارتفع مستواك إلى " + level(p)), false);
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.7f);
        }
        sync(p);
    }
}
