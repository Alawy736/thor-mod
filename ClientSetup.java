package dev.ninerealms.client;

import dev.ninerealms.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ClientSetup {
    private static final KeyMapping[] KEYS = {
        key("recall", GLFW.GLFW_KEY_R), key("strike", GLFW.GLFW_KEY_G),
        key("nova", GLFW.GLFW_KEY_H), key("flight", GLFW.GLFW_KEY_V), key("dodge", GLFW.GLFW_KEY_X),
        key("ultimate", GLFW.GLFW_KEY_C), key("shield", GLFW.GLFW_KEY_B)
    };
    private static CameraType previous;
    private static boolean wasThor;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.ninerealms." + name, code, "key.categories.ninerealms");
    }

    public static void init(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> { for (KeyMapping k : KEYS) e.register(k); });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(NineRealms.THROWN.get(), ThrownWeaponRenderer::new);
            e.registerEntityRenderer(NineRealms.BOLT.get(), BoltRenderer::new);
        });
        bus.addListener((RegisterClientExtensionsEvent e) -> e.registerItem(new IClientItemExtensions() {
            private ThorModel model;
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack,
                    EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) model = ThorModel.create();
                model.animate(wearer);
                return model;
            }
        }, NineRealms.HELMET.get(), NineRealms.CHEST.get()));
        Effects.init(bus);
        ThorMenu.init(bus);
        MapView.init(bus);
        NeoForge.EVENT_BUS.addListener(ClientSetup::tick);
        NeoForge.EVENT_BUS.addListener(ClientSetup::hud);
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(Effects.ZOOM));
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (int i = 0; i < KEYS.length; i++)
            while (KEYS[i].consumeClick()) PacketDistributor.sendToServer(new Network.Action(i));
        boolean thor = Powers.isThor(mc.player);
        // switch only when the armor goes on or off, so F5 keeps working
        if (thor && !wasThor) {
            previous = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!thor && wasThor && previous != null) {
            mc.options.setCameraType(previous);
        }
        wasThor = thor;
        while (Effects.ZOOM.consumeClick()) { Effects.zoom = (Effects.zoom + 1) % 3; Settings.save(); }
        // game HUD: two weapon slots
        if (hudActive(mc) && !mc.player.isCreative() && mc.player.getInventory().selected > 1) mc.player.getInventory().selected = 0;
    }

    private static boolean hudActive(Minecraft mc) {
        return mc.player != null && !mc.player.isSpectator()
                && Powers.isThor(mc.player) && !mc.options.getCameraType().isFirstPerson();
    }

    private static void hud(RenderGuiLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!hudActive(mc)) return;
        var name = event.getName();
        if (mc.player.isCreative()) {          // creative keeps its hotbar, gets map and panels
            if (name.equals(VanillaGuiLayers.HOTBAR)) ThorHud.panels(event.getGuiGraphics(), mc);
            return;
        }
        if (name.equals(VanillaGuiLayers.HOTBAR)) {
            event.setCanceled(true);
            ThorHud.draw(event.getGuiGraphics(), mc);
        } else if (name.equals(VanillaGuiLayers.PLAYER_HEALTH) || name.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || name.equals(VanillaGuiLayers.FOOD_LEVEL) || name.equals(VanillaGuiLayers.EXPERIENCE_BAR)
                || name.equals(VanillaGuiLayers.EXPERIENCE_LEVEL) || name.equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) {
            event.setCanceled(true);
        }
    }
}
