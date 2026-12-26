package dev.ninerealms.client;

import dev.ninerealms.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Slots bottom centre, bars bottom right, map bottom left, quest and level on top. */
final class ThorHud {
    private static final int LINE = 0xFF7C8AA3, DARK = 0xD0080B14, BLUE = 0xFF2F8CFF, TEXT = 0xFFDCE6F5;

    static void draw(GuiGraphics g, Minecraft mc) {
        var p = mc.player;
        int w = g.guiWidth(), h = g.guiHeight();
        var inv = p.getInventory();
        int x0 = w / 2 - 43, y = h - 32;
        g.fill(x0 - 30, y + 13, x0 - 3, y + 14, LINE);
        g.fill(x0 + 89, y + 13, x0 + 116, y + 14, LINE);
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * 30;
            boolean lit = i < 2 ? inv.selected == i : Network.clientEnergy >= 25;
            frame(g, x, y, 26, 26, lit ? BLUE : LINE);
            if (i < 2) {
                ItemStack s = inv.items.get(i);
                g.renderItem(s, x + 5, y + 5);
                g.renderItemDecorations(mc.font, s, x + 5, y + 5);
            } else {
                g.drawString(mc.font, "G", x + 11, y + 9, lit ? 0xFF9FD2FF : LINE);
            }
        }
        float hp = p.getHealth() / p.getMaxHealth();
        bar(g, mc, w - 128, h - 36, "❤", hp, hp < 0.3f ? 0xFFD03A3A : BLUE);
        bar(g, mc, w - 128, h - 18, "⚡", Network.clientEnergy / 100f, BLUE);
        panels(g, mc);
    }

    static void panels(GuiGraphics g, Minecraft mc) {
        int w = g.guiWidth(), h = g.guiHeight();
        MapView.mini(g, mc, 40, h - 40);
        int k = Network.clientKills % 10;
        frame(g, 6, 6, 128, 28, LINE);
        g.drawString(mc.font, "◆ اختبار العاصفة", 12, 11, TEXT);
        g.drawString(mc.font, "اهزم الوحوش: " + k + " / 10", 12, 22, 0xFF8FC6FF);
        int level = Math.min(30, 1 + Network.clientXp / 100);
        frame(g, w - 134, 6, 128, 28, LINE);
        g.drawString(mc.font, "◆ ثور — المستوى " + level, w - 128, 11, TEXT);
        g.fill(w - 128, 25, w - 12, 28, 0xFF1A2236);
        g.fill(w - 128, 25, w - 128 + (level >= 30 ? 116 : 116 * (Network.clientXp % 100) / 100), 28, BLUE);
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h, int edge) {
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, DARK);
        g.fill(x - 2, y - 2, x + 4, y - 1, edge);
        g.fill(x - 2, y - 2, x - 1, y + 4, edge);
        g.fill(x + w - 4, y + h + 1, x + w + 2, y + h + 2, edge);
        g.fill(x + w + 1, y + h - 4, x + w + 2, y + h + 2, edge);
    }

    private static void bar(GuiGraphics g, Minecraft mc, int x, int y, String icon, float v, int color) {
        frame(g, x, y, 14, 14, LINE);
        g.drawString(mc.font, icon, x + 4, y + 3, TEXT);
        frame(g, x + 18, y + 3, 100, 8, LINE);
        g.fill(x + 20, y + 5, x + 20 + (int) (96 * Math.max(0f, Math.min(1f, v))), y + 9, color);
    }
}
