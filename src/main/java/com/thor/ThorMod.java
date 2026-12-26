package com.thor;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ThorMod.ID)
public class ThorMod {
    public static final String ID = "thor";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);

    public static final DeferredItem<Item> MJOLNIR = ITEMS.register("mjolnir", () -> new MjolnirItem());

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownMjolnir>> THROWN =
            ENTITIES.register("thrown_mjolnir", () -> EntityType.Builder.<ThrownMjolnir>of(ThrownMjolnir::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(1).fireImmune().build("thrown_mjolnir"));

    public ThorMod(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(this::creativeTab);
        NeoForge.EVENT_BUS.addListener(this::heavyLanding);
        if (FMLEnvironment.dist == Dist.CLIENT) ThorClient.init(modBus);
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(MJOLNIR.get());
    }

    /** Hard landing while flying with the hammer creates a shockwave. */
    private void heavyLanding(PlayerFlyableFallEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getDistance() < 6 || !player.isHolding(MJOLNIR.get())) return;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(5), e -> e != player && !e.isAlliedTo(player))) {
            target.hurt(player.damageSources().playerAttack(player), 8F);
            target.knockback(1.5, player.getX() - target.getX(), player.getZ() - target.getZ());
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
        ThorLightning.bolt(player.level(), player.position(), player);
    }
}
