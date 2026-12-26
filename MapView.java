package dev.ninerealms.client;

import dev.ninerealms.ThrownWeapon;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Round minimap and a larger map (M), drawn from the loaded surface. North is up. */
final class MapView {
    private static final KeyMapping OPEN = new KeyMapping("key.ninerealms.map", GLFW.GLFW_KEY_M,
            "key.categories.ninerealms");
    private static final Grid SMALL = new Grid(32, 2), BIG = new Grid(64, 3);

    static void init(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OPEN));
        NeoForge.EVENT_BUS.addListener(MapView::tick);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        while (OPEN.consumeClick()) {
            BIG.scan(mc);
            mc.setScreen(new Full());
        }
        if (mc.player.tickCount % 10 == 0) SMALL.scan(mc);
    }

    static void mini(GuiGraphics g, Minecraft mc, int cx, int cy) { SMALL.draw(g, mc, cx, cy, 2); }

    private static final class Grid {
        final int size, step;
        final int[] colors;

        Grid(int size, int step) {
            this.size = size;
            this.step = step;
            colors = new int[size * size];
        }

        void scan(Minecraft mc) {
            var level = mc.level;
            var pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    int x = mc.player.getBlockX() + (i - size / 2) * step;
                    int z = mc.player.getBlockZ() + (j - size / 2) * step;
                    int color = 0xFF0C1020;
                    if (level.hasChunk(x >> 4, z >> 4)) {
                        pos.set(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                        int c = level.getBlockState(pos).getMapColor(level, pos).col;
                        // cold night tint
                        color = 0xFF000000 | ((c >> 16 & 255) * 2 / 5) << 16 | ((c >> 8 & 255) / 2) << 8
                                | Math.min(255, (c & 255) * 3 / 5 + 30);
                    }
                    colors[i * size + j] = color;
                }
            }
        }

        void draw(GuiGraphics g, Minecraft mc, int cx, int cy, int px) {
            int radius = size * px / 2;
            g.drawManaged(() -> {
                for (int i = 0; i < size; i++) {
                    for (int j = 0; j < size; j++) {
                        int x = i * px - radius, y = j * px - radius;
                        int d = x * x + y * y;
                        if (d > radius * radius) continue;
                        int c = d > (radius - 3) * (radius - 3) ? 0xFF7C8AA3 : colors[i * size + j];
                        g.fill(cx + x, cy + y, cx + x + px, cy + y + px, c);
                    }
                }
            });
            double scale = (double) px / step;
            for (Entity e : mc.level.entitiesForRendering()) {
                boolean weapon = e instanceof ThrownWeapon;
                if (!weapon && !(e instanceof Enemy)) continue;
                int x = (int) ((e.getX() - mc.player.getX()) * scale), y = (int) ((e.getZ() - mc.player.getZ()) * scale);
                if (x * x + y * y < (radius - 4) * (radius - 4))
                    g.fill(cx + x - 1, cy + y - 1, cx + x + 2, cy + y + 2, weapon ? 0xFF7FD0FF : 0xFFE0453C);
            }
            double yaw = Math.toRadians(mc.player.getYRot());
            for (int i = 0; i < 7; i++) {                       // facing pointer
                int x = cx - (int) Math.round(Math.sin(yaw) * i), y = cy + (int) Math.round(Math.cos(yaw) * i);
                g.fill(x - (i < 3 ? 1 : 0), y - (i < 3 ? 1 : 0), x + (i < 3 ? 2 : 1), y + (i < 3 ? 2 : 1), 0xFFFFFFFF);
            }
            g.drawString(mc.font, "N", cx - 2, cy - radius - 4, 0xFFFFFFFF);
        }
    }

    private static final class Full extends Screen {
        Full() { super(Component.literal("الخريطة")); }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            super.render(g, mouseX, mouseY, partial);
            int px = Math.max(1, Math.min(width - 40, height - 40) / BIG.size);
            BIG.draw(g, minecraft, width / 2, height / 2 + 8, px);
            g.drawCenteredString(font, title, width / 2, 8, 0xFF8FC6FF);
        }
    }
}
