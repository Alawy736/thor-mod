package dev.ninerealms;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NineRealms.ID)
public class NineRealms {
    public static final String ID = "ninerealms";

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final Holder<ArmorMaterial> STORM = MATERIALS.register("storm", () -> new ArmorMaterial(
            Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8,
                   ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3),
            20, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Items.NETHERITE_INGOT),
            List.of(new ArmorMaterial.Layer(rl("storm"))), 3.0f, 0.1f));

    public static final DeferredHolder<Item, Item> MJOLNIR = weapon("mjolnir", 7, -2.8f);
    public static final DeferredHolder<Item, Item> STORMFANG = weapon("stormfang", 9, -3.0f);
    public static final DeferredHolder<Item, Item> HELMET = armor("storm_helmet", ArmorItem.Type.HELMET);
    public static final DeferredHolder<Item, Item> CHEST = armor("storm_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredHolder<Item, Item> LEGS = armor("storm_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredHolder<Item, Item> BOOTS = armor("storm_boots", ArmorItem.Type.BOOTS);

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownWeapon>> THROWN =
            ENTITIES.register("thrown_weapon", () -> EntityType.Builder.<ThrownWeapon>of(ThrownWeapon::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f).clientTrackingRange(8).updateInterval(1).build("thrown_weapon"));

    public static final DeferredHolder<EntityType<?>, EntityType<Bolt>> BOLT =
            ENTITIES.register("bolt", () -> EntityType.Builder.<Bolt>of(Bolt::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(20).noSave().build("bolt"));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.ninerealms"))
                .icon(() -> new ItemStack(MJOLNIR.get()))
                .displayItems((p, out) -> List.of(MJOLNIR, STORMFANG, HELMET, CHEST, LEGS, BOOTS)
                        .forEach(i -> out.accept(i.get())))
                .build());
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static DeferredHolder<Item, Item> weapon(String name, int damage, float speed) {
        return ITEMS.register(name, () -> new ThorWeaponItem(new Item.Properties().stacksTo(1).fireResistant()
                .component(DataComponents.UNBREAKABLE, new Unbreakable(true))
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, damage, speed))));
    }

    private static DeferredHolder<Item, Item> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(STORM, type,
                new Item.Properties().stacksTo(1).fireResistant()
                        .component(DataComponents.UNBREAKABLE, new Unbreakable(true))));
    }

    public NineRealms(IEventBus bus) {
        ITEMS.register(bus);
        MATERIALS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener(Network::register);
        NeoForge.EVENT_BUS.addListener(Powers::tick);
        NeoForge.EVENT_BUS.addListener(Powers::fall);
        NeoForge.EVENT_BUS.addListener(Powers::logout);
        NeoForge.EVENT_BUS.addListener(Powers::shield);
        NeoForge.EVENT_BUS.addListener(Progress::kill);
        if (FMLEnvironment.dist == Dist.CLIENT) dev.ninerealms.client.ClientSetup.init(bus);
    }
}
