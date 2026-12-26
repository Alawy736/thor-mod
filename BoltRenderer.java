package dev.ninerealms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ninerealms.Bolt;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Forking, flickering lightning: blue glow around a white core. */
final class BoltRenderer extends EntityRenderer<Bolt> {
    BoltRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(Bolt e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        RandomSource random = RandomSource.create(e.getId() * 341L + e.tickCount / 2);
        Vector3f end = new Vector3f(e.getEnd());
        branch(vc, pose.last().pose(), random, new Vector3f(), end, end.length() * 0.12f, 1f, 5);
    }

    private static void branch(VertexConsumer vc, Matrix4f m, RandomSource r, Vector3f a, Vector3f b,
            float jitter, float width, int depth) {
        if (depth == 0) {
            segment(vc, m, a, b, 0.38f * width, 0.08f, 0.28f, 1f, 0.35f);
            segment(vc, m, a, b, 0.13f * width, 0.2f, 0.55f, 1f, 0.75f);
            segment(vc, m, a, b, 0.03f * width, 1f, 1f, 1f, 1f);
            return;
        }
        Vector3f mid = new Vector3f(a).add(b).mul(0.5f).add(offset(r, jitter));
        branch(vc, m, r, a, mid, jitter * 0.55f, width, depth - 1);
        branch(vc, m, r, mid, b, jitter * 0.55f, width, depth - 1);
        if (depth >= 3 && r.nextFloat() < 0.45f) {
            Vector3f fork = new Vector3f(b).sub(a).mul(0.45f).add(mid).add(offset(r, jitter * 2));
            branch(vc, m, r, mid, fork, jitter * 0.5f, width * 0.5f, depth - 2);
        }
    }

    private static Vector3f offset(RandomSource r, float s) {
        return new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f).mul(2 * s);
    }

    private static void segment(VertexConsumer vc, Matrix4f m, Vector3f a, Vector3f b, float w,
            float red, float green, float blue, float alpha) {
        Vector3f dir = new Vector3f(b).sub(a);
        if (dir.lengthSquared() < 1.0e-6f) return;
        dir.normalize();
        Vector3f up = Math.abs(dir.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f p = new Vector3f(dir).cross(up).normalize();
        Vector3f q = new Vector3f(dir).cross(p).normalize();
        for (Vector3f side : new Vector3f[] {p, q}) {
            Vector3f o = new Vector3f(side).mul(w);
            Vector3f[] v = {new Vector3f(a).sub(o), new Vector3f(a).add(o), new Vector3f(b).add(o), new Vector3f(b).sub(o)};
            for (int i = 0; i < 4; i++) vc.addVertex(m, v[i].x, v[i].y, v[i].z).setColor(red, green, blue, alpha);
            for (int i = 3; i >= 0; i--) vc.addVertex(m, v[i].x, v[i].y, v[i].z).setColor(red, green, blue, alpha);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Bolt e) { return InventoryMenu.BLOCK_ATLAS; }
}
