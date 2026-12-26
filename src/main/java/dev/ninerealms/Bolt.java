package dev.ninerealms;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Short-lived visual lightning from its position to position + end. */
public class Bolt extends Entity {
    private static final EntityDataAccessor<Vector3f> END =
            SynchedEntityData.defineId(Bolt.class, EntityDataSerializers.VECTOR3);

    public Bolt(EntityType<? extends Bolt> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(END, new Vector3f()); }
    public void setEnd(Vec3 v) { entityData.set(END, v.toVector3f()); }
    public Vector3f getEnd() { return entityData.get(END); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount < 4) level().setSkyFlashTime(2);
        if (!level().isClientSide && tickCount > 9) discard();
    }

    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 65536; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
