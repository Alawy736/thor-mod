package com.thor;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class ThorClient {
    private static final KeyMapping TOGGLE_HUD = new KeyMapping("key.thor.hud",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.thor");
    private static boolean thorHud = true;

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(ThorMod.THROWN.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.6F, true)));
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(TOGGLE_HUD));
        modBus.addListener((RegisterGuiLayersEvent e) ->
                e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(ThorMod.ID, "hud"), ThorClient::draw));
        NeoForge.EVENT_BUS.addListener(ThorClient::hideVanilla);
        NeoForge.EVENT_BUS.addListener(ThorClient::tick);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) ->
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
    }

    private static boolean active() {
        LocalPlayer player = Minecraft.getInstance().player;
        return thorHud && player != null && !player.isSpectator();
    }

    private static void tick(ClientTickEvent.Post event) {
        while (TOGGLE_HUD.consumeClick()) thorHud = !thorHud;
        Minecraft mc = Minecraft.getInstance();
        // only 3 slots while the Thor HUD is on
        if (active() && mc.screen == null && mc.player.getInventory().selected > 2) {
            mc.player.getInventory().selected = mc.player.getInventory().selected == 8 ? 2 : 0;
        }
    }

    private static void hideVanilla(RenderGuiLayerEvent.Pre event) {
        if (!active()) return;
        ResourceLocation name = event.getName();
        if (name.equals(VanillaGuiLayers.HOTBAR) || name.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || name.equals(VanillaGuiLayers.FOOD_LEVEL) || name.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || name.equals(VanillaGuiLayers.EXPERIENCE_BAR) || name.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            event.setCanceled(true);
        }
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.options.hideGui) return;
        LocalPlayer player = mc.player;

        // health (top right) and food as stamina
        bar(g, g.guiWidth() - 130, 10, player.getHealth() / player.getMaxHealth(), 0xFF9B1C1C);
        bar(g, g.guiWidth() - 130, 20, player.getFoodData().getFoodLevel() / 20F, 0xFFB8C0C8);
        float charge = 1F - player.getCooldowns().getCooldownPercent(ThorMod.MJOLNIR.get(), 0);
        bar(g, g.guiWidth() - 130, 30, charge, 0xFF2EA8FF);

        // 3 slots, bottom left
        int y = g.guiHeight() - 32;
        for (int i = 0; i < 3; i++) {
            int x = 10 + i * 26;
            boolean selected = player.getInventory().selected == i;
            g.fill(x - 1, y - 1, x + 23, y + 23, selected ? 0xFF2EA8FF : 0xFF6B737C);
            g.fill(x, y, x + 22, y + 22, 0xE00B0E12);
            ItemStack stack = player.getInventory().getItem(i);
            g.renderItem(stack, x + 3, y + 3);
            g.renderItemDecorations(mc.font, stack, x + 3, y + 3);
        }
    }

    private static void bar(GuiGraphics g, int x, int y, float value, int color) {
        g.fill(x - 1, y - 1, x + 121, y + 6, 0xFF6B737C);
        g.fill(x, y, x + 120, y + 5, 0xE00B0E12);
        g.fill(x, y, x + (int) (120 * Math.max(0F, Math.min(1F, value))), y + 5, color);
    }
}
