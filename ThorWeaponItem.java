package dev.ninerealms;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public class ThorWeaponItem extends Item {
    public ThorWeaponItem(Properties p) { super(p); }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof ServerPlayer player) || getUseDuration(stack, user) - timeLeft < 8) return;
        ThrownWeapon thrown = new ThrownWeapon(NineRealms.THROWN.get(), level);
        thrown.setOwner(player);
        thrown.setWeapon(stack.copy());
        thrown.setPos(player.getX(), player.getEyeY() - 0.2, player.getZ());
        var look = player.getLookAngle();
        var right = look.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
        var from = player.getEyePosition().add(right.scale(1.05)).add(0, 0.2, 0);
        var hit = level.clip(new net.minecraft.world.level.ClipContext(from, from.add(look.scale(60)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        thrown.setDeltaMovement(hit.getLocation().subtract(thrown.position()).normalize().scale(2.2));
        if (level.addFreshEntity(thrown)) {
            stack.shrink(1); // the entity now holds the only copy
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1f, 0.8f);
        }
    }
}
