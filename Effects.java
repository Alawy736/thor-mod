package dev.ninerealms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ninerealms.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Throw wind-up spin, storm sky and over-the-shoulder camera. */
final class Effects {
    static final net.minecraft.client.KeyMapping ZOOM = new net.minecraft.client.KeyMapping(
            "key.ninerealms.zoom", org.lwjgl.glfw.GLFW.GLFW_KEY_Z, "key.categories.ninerealms");
    static int zoom = 1;
    private static float shake, distance = 5f;
    private static int lastStorm;
    private static float aim;
    private static ClientLevel stormLevel;
    private static float fade, baseRain, baseThunder;

    static void init(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            for (var item : new net.minecraft.world.item.Item[] {NineRealms.MJOLNIR.get(), NineRealms.STORMFANG.get()})
                ItemProperties.register(item, NineRealms.rl("charging"), (stack, level, entity, seed) ->
                        entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1f : 0f);
        }));
        bus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (var skin : e.getSkins())
                if (e.getSkin(skin) instanceof PlayerRenderer r) r.addLayer(new Spin(r));
        });
        NeoForge.EVENT_BUS.addListener(Effects::storm);
        NeoForge.EVENT_BUS.addListener(Effects::fog);
        NeoForge.EVENT_BUS.addListener(Effects::mist);
        NeoForge.EVENT_BUS.addListener(Effects::grade);
        NeoForge.EVENT_BUS.addListener(Effects::firstPersonSpin);
        NeoForge.EVENT_BUS.addListener(Effects::distance);
        NeoForge.EVENT_BUS.addListener(Effects::shoulder);
        NeoForge.EVENT_BUS.addListener(Effects::crosshair);
    }

    private static boolean charging(AbstractClientPlayer p) {
        return p.isUsingItem() && p.getUseItem().getItem() instanceof ThorWeaponItem;
    }

    private static boolean shoulderView() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && Powers.isThor(mc.player)
                && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK;
    }

    private static void storm(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level != stormLevel) {
            stormLevel = level;
            fade = 0;
            Network.clientStorm = 0;
            if (level == null) return;
        }
        if (mc.isPaused()) return;
        if (Network.clientStorm > lastStorm) shake = 1f;
        lastStorm = Network.clientStorm;
        shake = Math.max(0f, shake - 0.07f);
        boolean aiming = mc.player != null && charging(mc.player);
        aim = aiming ? Math.min(1f, aim + 0.12f) : Math.max(0f, aim - 0.1f);
        if (mc.player != null && Powers.isThor(mc.player) && mc.player.tickCount % 4 == 0)
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, mc.player.getRandomX(0.8), mc.player.getRandomY(),
                    mc.player.getRandomZ(0.8), 0, 0, 0);
        if (mc.player != null && charging(mc.player)) {
            for (int i = 0; i < 2; i++)
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, mc.player.getRandomX(1.2), mc.player.getRandomY(),
                        mc.player.getRandomZ(1.2), 0, 0.1, 0);
        }
        boolean thor = mc.player != null && Powers.isThor(mc.player);
        boolean striking = Network.clientStorm > 0;
        float target = !Settings.dark ? 0f : striking ? 1f : thor ? 0.7f : 0f;
        if (target == 0 && fade == 0) return;
        if (thor && level.random.nextInt(220) == 0) {          // distant ambient lightning
            level.setSkyFlashTime(2);
            level.playLocalSound(mc.player.getX(), mc.player.getY() + 30, mc.player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.35f, 0.6f, false);
        }
        if (fade == 0) {
            baseRain = level.getRainLevel(1f);
            baseThunder = level.getThunderLevel(1f);
        }
        if (striking) Network.clientStorm--;
        fade = fade < target ? Math.min(target, fade + 0.08f) : Math.max(target, fade - 0.02f);
        level.setRainLevel(Math.max(baseRain, fade));
        level.setThunderLevel(Math.max(baseThunder, fade));
    }

    private static void fog(ViewportEvent.ComputeFogColor event) {
        float grey = (event.getRed() + event.getGreen() + event.getBlue()) / 3f;
        float k = 0.55f * fade;
        event.setRed(event.getRed() * (1 - fade) + grey * fade * (1 - k) * 0.8f);
        event.setGreen(event.getGreen() * (1 - fade) + grey * fade * (1 - k) * 0.9f);
        event.setBlue(event.getBlue() * (1 - fade) + grey * fade * (1 - k) * 1.15f);
    }

    private static void mist(ViewportEvent.RenderFog event) {
        if (fade == 0 || event.getType() != FogType.NONE) return;
        event.setNearPlaneDistance(event.getNearPlaneDistance() * (1 - 0.8f * fade));
        event.setFarPlaneDistance(event.getFarPlaneDistance() * (1 - 0.35f * fade));
        event.setCanceled(true);
    }

    /** Dim cold grade and vignette, drawn under the HUD. */
    private static void grade(RenderGuiEvent.Pre event) {
        if (fade == 0) return;
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, (int) (60 * fade) << 24 | 0x050A18);
        int edge = (int) (170 * fade) << 24;
        g.fillGradient(0, 0, w, h / 3, edge, 0);
        g.fillGradient(0, h * 2 / 3, w, h, 0, edge);
    }

    private static void distance(CalculateDetachedCameraDistanceEvent event) {
        if (!shoulderView()) return;
        float base = zoom == 0 ? 3.5f : zoom == 1 ? 5f : 7f;
        distance += (base - distance) * 0.12f;                 // smooth zoom
        event.setDistance(distance + (2.4f - distance) * aim);
    }

    private static void shoulder(ViewportEvent.ComputeCameraAngles event) {
        if (Settings.shake && shake > 0) {
            double t = Minecraft.getInstance().player.tickCount + event.getPartialTick();
            event.setPitch(event.getPitch() + (float) Math.sin(t * 2.7) * shake * 1.5f);
            event.setYaw(event.getYaw() + (float) Math.cos(t * 3.3) * shake);
        }
        if (shoulderView()) event.getCamera().move(0f, 0.35f - 0.15f * aim, (-0.8f - 0.25f * aim) * Settings.side);
    }

    private static void crosshair(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR) || !shoulderView()) return;
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        if (aim == 0) {
            g.fill(x - 4, y, x + 5, y + 1, 0xFF8FC6FF);
            g.fill(x, y - 4, x + 1, y + 5, 0xFF8FC6FF);
            return;
        }
        for (int i = 0; i < 24; i++) {                         // aim ring
            double a = Math.PI * i / 12 + aim;
            int r = 14 - (int) (6 * aim);
            int px = x + (int) Math.round(Math.cos(a) * r), py = y + (int) Math.round(Math.sin(a) * r);
            g.fill(px, py, px + 1, py + 1, 0xFF8FC6FF);
        }
        g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
        int edge = (int) (150 * aim) << 24;
        g.fillGradient(0, 0, g.guiWidth(), g.guiHeight() / 4, edge, 0);
        g.fillGradient(0, g.guiHeight() * 3 / 4, g.guiWidth(), g.guiHeight(), 0, edge);
    }

    private static void drawSpinning(ItemStack stack, AbstractClientPlayer p, PoseStack pose,
            MultiBufferSource buffers, int light, float age) {
        pose.mulPose(Axis.XP.rotationDegrees(age * 55f));
        pose.translate(0, 0.45, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, p.level(), p.getId());
    }

    private static void firstPersonSpin(RenderHandEvent event) {
        var p = Minecraft.getInstance().player;
        if (p == null || !charging(p) || event.getHand() != p.getUsedItemHand()) return;
        event.setCanceled(true);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.6, -0.25, -1.1);
        pose.scale(0.6f, 0.6f, 0.6f);
        drawSpinning(p.getUseItem(), p, pose, event.getMultiBufferSource(), event.getPackedLight(),
                p.tickCount + event.getPartialTick());
        pose.popPose();
    }

    private static final class Spin extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Spin(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p,
                float swing, float amount, float partial, float age, float headYaw, float headPitch) {
            if (!charging(p)) return;
            pose.pushPose();
            getParentModel().rightArm.translateAndRotate(pose);
            pose.translate(0, 0.65, 0);
            drawSpinning(p.getUseItem(), p, pose, buffers, light, age);
            pose.popPose();
        }
    }
}
