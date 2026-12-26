package dev.ninerealms;

import net.minecraft.core.particles.ParticleTypes;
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
    private boolean returning;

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
            if (!(getOwner() instanceof ServerPlayer owner) || owner.isRemoved() || !owner.isAlive()
                    || owner.level() != level()) {
                drop();
                return;
            }
            if (tickCount > 25) returning = true;
            if (returning) {
                Vec3 to = owner.getEyePosition().subtract(position());
                if (to.length() < 2.0) {
                    ItemStack stack = getWeapon().copy();
                    if (owner.getMainHandItem().isEmpty()) owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                    else if (!owner.getInventory().add(stack)) owner.drop(stack, false);
                    discard();
                    return;
                }
                setDeltaMovement(to.normalize().scale(1.7));
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().inflate(0.6), e -> e != owner && e.isAlive())) {
                    e.hurt(damageSources().playerAttack(owner), 10f);
                }
            } else {
                HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hit instanceof EntityHitResult eh) {
                    eh.getEntity().hurt(damageSources().playerAttack(owner), 14f);
                    returning = true;
                } else if (hit.getType() == HitResult.Type.BLOCK) {
                    returning = true;
                }
            }
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 4, 0.2, 0.2, 0.2, 0.05);
            hasImpulse = true;
        }
        Vec3 next = position().add(getDeltaMovement());
        setPos(next.x, next.y, next.z);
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
