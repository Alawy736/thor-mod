package dev.ninerealms.client;

import dev.ninerealms.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Health and power top right, three slots bottom left. */
final class ThorHud {
    private static final int FRAME = 0xFF515A6B, DARK = 0xE607090F, BLUE = 0xFF2F8CFF;

    static void draw(GuiGraphics g, Minecraft mc) {
        var p = mc.player;
        int w = g.guiWidth();
        float hp = Math.min(1f, p.getHealth() / p.getMaxHealth());
        boolean warn = hp < 0.3f && p.tickCount / 5 % 2 == 0;
        int hpColor = warn ? 0xFFFF6A5A : 0xFFB01E28;
        bar(g, w - 130, 10, 100, 7, hp, hpColor);
        bar(g, w - 120, 21, 90, 5, Network.clientEnergy / 100f, BLUE);
        bar(g, w - 110, 30, 80, 3, p.getFoodData().getFoodLevel() / 20f, 0xFFC5CDD8);
        bolt(g, w - 24, 8, warn ? 0xFFFF6A5A : hp > 0.99f ? 0xFFCFE8FF : BLUE);
        if (hp < 0.3f) {
            g.fillGradient(0, 0, w, 30, 0x60900000, 0);
            g.fillGradient(0, g.guiHeight() - 30, w, g.guiHeight(), 0, 0x60900000);
        }
        int y = g.guiHeight() - 32;
        var inv = p.getInventory();
        for (int i = 0; i < 2; i++) {
            int x = 10 + i * 28;
            slot(g, x, y, inv.selected == i);
            ItemStack s = inv.items.get(i);
            g.renderItem(s, x + 4, y + 4);
            g.renderItemDecorations(mc.font, s, x + 4, y + 4);
        }
        boolean ready = Network.clientEnergy >= 25;
        slot(g, 66, y, ready);
        bolt(g, 73, y + 4, ready ? 0xFF9FD2FF : FRAME);
        g.drawString(mc.font, "G", 68, y - 10, 0xFFC5CDD8);
        if (!p.getOffhandItem().isEmpty()) g.renderItem(p.getOffhandItem(), 98, y + 4);
    }

    private static void slot(GuiGraphics g, int x, int y, boolean lit) {
        g.fill(x, y, x + 24, y + 24, lit ? BLUE : FRAME);
        g.fill(x + 1, y + 1, x + 23, y + 23, DARK);
        g.fill(x - 1, y - 1, x + 4, y + 1, FRAME);
        g.fill(x + 20, y + 23, x + 25, y + 25, FRAME);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float v, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, FRAME);
        g.fill(x, y, x + w, y + h, DARK);
        int fill = (int) (w * Math.max(0f, Math.min(1f, v)));
        g.fill(x + w - fill, y, x + w, y + h, color);
    }

    private static void bolt(GuiGraphics g, int x, int y, int color) {
        int[][] rows = {{7, 6}, {6, 6}, {5, 6}, {4, 6}, {3, 8}, {2, 10}, {6, 5}, {5, 5}, {5, 4}, {4, 3}, {4, 2}, {3, 2}};
        for (int i = 0; i < rows.length; i++)
            g.fill(x + rows[i][0], y + i * 2, x + rows[i][0] + rows[i][1], y + i * 2 + 2, color);
    }
}
