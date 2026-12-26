package dev.ninerealms;

import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public class ThrownWeapon extends Projectile {
    private static final EntityDataAccessor<ItemStack> WEAPON =
            SynchedEntityData.defineId(ThrownWeapon.class, EntityDataSerializers.ITEM_STACK);
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("nr_weapon", Comparator.comparingLong(ChunkPos::toLong), 40);
    private boolean returning;
    private double travelled;

    public ThrownWeapon(EntityType<? extends ThrownWeapon> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(WEAPON, ItemStack.EMPTY); }
    public ItemStack getWeapon() { return entityData.get(WEAPON); }
    public void setWeapon(ItemStack s) { entityData.set(WEAPON, s); }
    public void recall() { returning = true; }

    @Override protected boolean canHitEntity(Entity e) { return e != getOwner() && super.canHitEntity(e); }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (!(getOwner() instanceof ServerPlayer owner) || owner.isRemoved() || !owner.isAlive()) {
                drop();
                return;
            }
            if (owner.level() != level()) {
                giveBack(owner);
                return;
            }
            // keep the chunk ticking so the weapon can always be recalled
            server.getChunkSource().addRegionTicket(TICKET, chunkPosition(), 2, chunkPosition());
            if (returning) {
                noPhysics = true;
                Vec3 to = owner.getEyePosition().subtract(position());
                if (to.length() < 3.0) {
                    giveBack(owner);
                    return;
                }
                setDeltaMovement(to.normalize().scale(2.8));
                strikeAround(owner);
            } else if (getDeltaMovement().lengthSqr() > 0.01) {
                travelled += getDeltaMovement().length();
                HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hit.getType() != HitResult.Type.MISS) {
                    setPos(hit.getLocation().subtract(getDeltaMovement().normalize().scale(0.4)));
                    setDeltaMovement(Vec3.ZERO);
                    hurtMarked = true;
                    impact(owner);
                } else if (travelled > 1000 || getY() > 400 || getY() < level().getMinBuildHeight() - 20) {
                    setDeltaMovement(Vec3.ZERO);
                    hurtMarked = true;
                } else {
                    strikeAround(owner);
                }
            }
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 5, 0.25, 0.25, 0.25, 0.08);
            hasImpulse = true;
        }
        Vec3 next = position().add(getDeltaMovement());
        setPos(next.x, next.y, next.z);
    }

    private void strikeAround(ServerPlayer owner) {
        var path = getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.4);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, path,
                t -> t != owner && t.isAlive())) {
            e.hurt(damageSources().playerAttack(owner), 14f * Progress.power(owner));
        }
    }

    /** Blast effect and area damage; blocks are left intact. */
    private void impact(ServerPlayer owner) {
        ServerLevel server = (ServerLevel) level();
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(), getZ(), 30, 1.2, 0.4, 1.2, 0.04);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5, getZ(), 120, 1.5, 1, 1.5, 0.6);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2f, 0.8f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3;
            Powers.bolt(server, position(), position().add(Math.cos(a) * 4, 0.2, Math.sin(a) * 4));
        }
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4),
                t -> t != owner && t.isAlive())) {
            e.hurt(damageSources().playerAttack(owner), 16f * Progress.power(owner));
            e.knockback(1.4, getX() - e.getX(), getZ() - e.getZ());
        }
    }

    void giveBack(ServerPlayer owner) {
        ItemStack stack = getWeapon().copy();
        if (owner.getMainHandItem().isEmpty()) owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        else if (!owner.getInventory().add(stack)) owner.drop(stack, false);
        discard();
    }

    /** Never lose the weapon: leave it in the world, reserved for its owner. */
    private void drop() {
        ItemEntity item = new ItemEntity(level(), getX(), getY(), getZ(), getWeapon().copy());
        item.setUnlimitedLifetime();
        item.setNoGravity(true);
        item.setDeltaMovement(Vec3.ZERO);
        if (level().addFreshEntity(item)) discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!getWeapon().isEmpty()) tag.put("Weapon", getWeapon().save(registryAccess()));
        tag.putBoolean("Returning", returning);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWeapon(ItemStack.parseOptional(registryAccess(), tag.getCompound("Weapon")));
        returning = tag.getBoolean("Returning");
    }
}
