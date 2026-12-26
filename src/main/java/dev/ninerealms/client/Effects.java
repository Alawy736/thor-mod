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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Throw wind-up spin, storm sky and over-the-shoulder camera. */
final class Effects {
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
        if (mc.player != null && charging(mc.player)) {
            for (int i = 0; i < 2; i++)
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, mc.player.getRandomX(1.2), mc.player.getRandomY(),
                        mc.player.getRandomZ(1.2), 0, 0.1, 0);
        }
        boolean active = Network.clientStorm > 0;
        if (!active && fade == 0) return;
        if (fade == 0) {
            baseRain = level.getRainLevel(1f);
            baseThunder = level.getThunderLevel(1f);
        }
        if (active) Network.clientStorm--;
        fade = active ? Math.min(1f, fade + 0.08f) : Math.max(0f, fade - 0.02f);
        level.setRainLevel(Math.max(baseRain, fade));
        level.setThunderLevel(Math.max(baseThunder, fade));
    }

    private static void fog(ViewportEvent.ComputeFogColor event) {
        float k = 1f - 0.65f * fade;
        event.setRed(event.getRed() * k);
        event.setGreen(event.getGreen() * k);
        event.setBlue(event.getBlue() * k);
    }

    private static void distance(CalculateDetachedCameraDistanceEvent event) {
        if (shoulderView()) event.setDistance(5f);
    }

    private static void shoulder(ViewportEvent.ComputeCameraAngles event) {
        if (shoulderView()) event.getCamera().move(0f, 0.35f, -0.8f);
    }

    private static void crosshair(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR) || !shoulderView()) return;
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        g.fill(x - 4, y, x + 5, y + 1, 0xFFFFD36A);
        g.fill(x, y - 4, x + 1, y + 5, 0xFFFFD36A);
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
