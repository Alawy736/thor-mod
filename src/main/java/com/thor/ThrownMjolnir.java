package com.thor;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownMjolnir extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Boolean> RETURNING =
            SynchedEntityData.defineId(ThrownMjolnir.class, EntityDataSerializers.BOOLEAN);

    public ThrownMjolnir(EntityType<? extends ThrownMjolnir> type, Level level) {
        super(type, level);
    }

    public ThrownMjolnir(Level level, LivingEntity owner) {
        super(ThorMod.THROWN.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ThorMod.MJOLNIR.get();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RETURNING, false);
    }

    private boolean returning() { return entityData.get(RETURNING); }

    private void startReturn() { entityData.set(RETURNING, true); }

    @Override
    protected double getDefaultGravity() { return 0; }

    @Override
    public void tick() {
        Entity owner = getOwner();
        if (!level().isClientSide) {
            if (owner == null) {
                // owner offline: leave the hammer as an item so it is never lost
                if (tickCount > 40) drop();
                return;
            }
            if (!owner.isAlive() || owner.level() != level()) { drop(); return; }
            if (tickCount > 25 || getY() < level().getMinBuildHeight()) startReturn();
        }
        if (returning() && owner != null) {
            noPhysics = true;
            Vec3 to = owner.getEyePosition().subtract(position());
            if (!level().isClientSide && to.length() < 2.2 && owner instanceof Player player) {
                give(player);
                return;
            }
            setDeltaMovement(to.normalize().scale(Math.min(2.2, to.length())));
        }
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    private void give(Player player) {
        ItemStack stack = getItem().copy();
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        playSound(SoundEvents.TRIDENT_RETURN, 1F, 0.8F);
        discard();
    }

    private void drop() {
        spawnAtLocation(getItem().copy());
        discard();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !returning() && target != getOwner() && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide || returning()) return;
        Entity owner = getOwner();
        result.getEntity().hurt(damageSources().thrown(this, owner), 12F);
        ThorLightning.strike(level(), result.getEntity().position(), owner);
        startReturn();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide || returning()) return;
        playSound(SoundEvents.ANVIL_LAND, 0.6F, 0.6F);
        startReturn();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Returning", returning());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(RETURNING, tag.getBoolean("Returning"));
    }
}
