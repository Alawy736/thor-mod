package dev.ninerealms;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

public final class Powers {
    public static final int RECALL = 0, STRIKE = 1, NOVA = 2, FLIGHT = 3, DODGE = 4, ULTIMATE = 5, SHIELD = 6;
    private static final String ENERGY = "nr_energy", FLY = "nr_flight", READY = "nr_ready";
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.25f, 0.6f, 1f), 1.6f);

    public static boolean isThor(Player p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(NineRealms.CHEST.get());
    }

    private static int energy(Player p) {
        return p.getPersistentData().contains(ENERGY) ? p.getPersistentData().getInt(ENERGY) : 100;
    }

    private static boolean spend(Player p, int cost) {
        if (energy(p) < cost) return false;
        p.getPersistentData().putInt(ENERGY, energy(p) - cost);
        return true;
    }

    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var data = p.getPersistentData();
        if (data.getBoolean(FLY)) {
            boolean drained = p.getAbilities().flying && p.tickCount % 10 == 0 && !spend(p, 1);
            if (!isThor(p) || drained) stopFlight(p);
        }
        boolean flying = data.getBoolean(FLY) && p.getAbilities().flying;
        if (!flying && p.tickCount % 5 == 0 && energy(p) < 100) data.putInt(ENERGY, energy(p) + 1);
        if (p.tickCount % 20 == 0) Progress.sync(p);
        if (p.tickCount % 5 == 0) PacketDistributor.sendToPlayer(p, new Network.Energy(energy(p)));
    }

    private static void stopFlight(ServerPlayer p) {
        p.getPersistentData().putBoolean(FLY, false);
        if (!p.isCreative() && !p.isSpectator()) {
            p.getAbilities().mayfly = false;
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
    }

    public static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player p) || !isThor(p)) return;
        event.setCanceled(true);
        if (p instanceof ServerPlayer sp && event.getDistance() > 7) {
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * i / 3;
                bolt(sp.serverLevel(), sp.position().add(0, 0.3, 0), sp.position().add(Math.cos(a) * 5, 0.1, Math.sin(a) * 5));
            }
            sp.serverLevel().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, sp.getX(), sp.getY() + 0.2, sp.getZ(), 40, 2, 0.1, 2, 0.02);
            blast(sp, sp.position(), 5, 10f);
        }
    }

    public static void act(ServerPlayer p, int action) {
        if (p.isSpectator() || !p.isAlive()) return;
        ServerLevel level = p.serverLevel();
        if (action == RECALL) {
            level.getEntities(NineRealms.THROWN.get(), e -> e.getOwner() == p).forEach(ThrownWeapon::recall);
            return;
        }
        if (!isThor(p)) return;
        if (action == FLIGHT) {
            if (p.getPersistentData().getBoolean(FLY)) stopFlight(p);
            else if (energy(p) > 0 && !p.isCreative()) {
                p.getPersistentData().putBoolean(FLY, true);
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            }
            return;
        }
        int need = action == SHIELD ? 2 : action == NOVA ? 3 : action == ULTIMATE ? 5 : 1;
        if (!p.isCreative() && Progress.level(p) < need) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("تنفتح عند المستوى " + need), true);
            return;
        }
        long now = level.getGameTime();
        var data = p.getPersistentData();
        if (action == DODGE) {
            if (now < data.getLong("nr_dodge") || !spend(p, 10)) return;
            data.putLong("nr_dodge", now + 16);
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            p.setDeltaMovement(look.scale(1.4).add(0, 0.25, 0));
            p.hurtMarked = true;
            p.invulnerableTime = 15;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.2);
            return;
        }
        if (action == SHIELD) {
            if (now < data.getLong("nr_shield") || !spend(p, 30)) return;
            data.putLong("nr_shield", now + 120);
            level.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.6f, 1.6f);
            return;
        }
        boolean armed = p.getMainHandItem().getItem() instanceof ThorWeaponItem;
        if (!armed || level.getGameTime() < p.getPersistentData().getLong(READY)) return;
        if (action == STRIKE && spend(p, 25)) {
            Vec3 eye = p.getEyePosition();
            HitResult block = p.pick(48, 1f, false);
            Vec3 end = block.getLocation();
            EntityHitResult ent = ProjectileUtil.getEntityHitResult(level, p, eye, end,
                    new AABB(eye, end).inflate(1), e -> e instanceof LivingEntity && e != p);
            if (ent != null) end = ent.getEntity().position();
            bolt(level, end.add(0, 40, 0), end);
            bolt(level, p.getEyePosition().add(p.getLookAngle()), end);
            PacketDistributor.sendToPlayersInDimension(level, new Network.Storm(200));
            blast(p, end, 3, 16f);
        } else if (action == NOVA && spend(p, 40)) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4;
                bolt(level, p.position().add(0, 1, 0), p.position().add(Math.cos(a) * 6, 0.2, Math.sin(a) * 6));
            }
            bolt(level, p.position().add(0, 40, 0), p.position().add(0, 1, 0));
            PacketDistributor.sendToPlayersInDimension(level, new Network.Storm(200));
            blast(p, p.position(), 6, 10f);
        } else if (action == ULTIMATE && now >= data.getLong("nr_ult") && spend(p, 80)) {
            data.putLong("nr_ult", now + 1200);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16),
                    t -> t != p && t.isAlive() && t instanceof net.minecraft.world.entity.monster.Enemy)) {
                bolt(level, e.position().add(0, 40, 0), e.position());
                e.hurt(level.damageSources().indirectMagic(p, p), 30f);
            }
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * i / 5;
                Vec3 at = p.position().add(Math.cos(a) * 9, 0, Math.sin(a) * 9);
                bolt(level, at.add(0, 40, 0), at);
            }
            level.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 4f, 0.8f);
            PacketDistributor.sendToPlayersInDimension(level, new Network.Storm(300));
        } else return;
        p.getPersistentData().putLong(READY, level.getGameTime() + 20);
    }

    private static void blast(ServerPlayer p, Vec3 at, double radius, float damage) {
        ServerLevel level = p.serverLevel();
        AABB box = new AABB(at, at).inflate(radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
            e.hurt(level.damageSources().indirectMagic(p, p), damage * Progress.power(p));
            e.knockback(0.8, at.x - e.getX(), at.z - e.getZ());
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.5, at.z, 80, radius / 3, 0.5, radius / 3, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2f, 1.2f);
    }

    static void bolt(ServerLevel level, Vec3 from, Vec3 to) {
        Bolt bolt = new Bolt(NineRealms.BOLT.get(), level);
        bolt.setPos(from.x, from.y, from.z);
        bolt.setEnd(to.subtract(from));
        level.addFreshEntity(bolt);
    }

    public static void shield(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !isThor(p)
                || p.level().getGameTime() >= p.getPersistentData().getLong("nr_shield")) return;
        event.setAmount(event.getAmount() * 0.4f);
        p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 20, 0.6, 0.8, 0.6, 0.1);
    }

    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        for (ServerLevel level : p.server.getAllLevels())
            level.getEntities(NineRealms.THROWN.get(), e -> e.getOwner() == p).forEach(e -> e.giveBack(p));
    }
}
