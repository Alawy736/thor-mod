package com.thor;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ThorLightning {
    /** Visual-only bolt: no fires, no damage to the caster or dropped items. */
    public static void bolt(Level level, Vec3 pos, Entity caster) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(pos);
        bolt.setVisualOnly(true);
        if (caster instanceof ServerPlayer player) bolt.setCause(player);
        level.addFreshEntity(bolt);
    }

    public static void strike(Level level, Vec3 pos, Entity caster) {
        bolt(level, pos, caster);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(pos, 6, 6, 6),
                e -> e != caster && (caster == null || !e.isAlliedTo(caster)))) {
            target.hurt(level.damageSources().lightningBolt(), 10F);
        }
    }
}
