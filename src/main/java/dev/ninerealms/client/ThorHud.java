package dev.ninerealms.client;

import dev.ninerealms.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

final class ThorHud {
    private static final int GOLD = 0xFFD4A63A, DARK = 0xE0101522, BLUE = 0xFF45B4FF;

    static void draw(GuiGraphics g, Minecraft mc) {
        int left = g.guiWidth() / 2 - 91, top = g.guiHeight() - 22;
        g.fill(left - 2, top - 1, left + 184, top + 22, GOLD);
        g.fillGradient(left, top + 1, left + 182, top + 21, 0xF01B2438, DARK);
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            int x = left + 1 + i * 20;
            if (i == inv.selected) {
                g.fill(x, top + 1, x + 20, top + 21, BLUE);
                g.fill(x + 1, top + 2, x + 19, top + 20, 0xFF14304F);
            } else {
                g.fill(x + 19, top + 3, x + 20, top + 19, 0x80D4A63A);
            }
            item(g, mc, inv.items.get(i), x + 2, top + 3);
        }
        ItemStack off = mc.player.getOffhandItem();
        if (!off.isEmpty()) {
            g.fill(left - 26, top - 1, left - 4, top + 22, GOLD);
            g.fill(left - 24, top + 1, left - 6, top + 21, DARK);
            item(g, mc, off, left - 23, top + 3);
        }
        int h = 20 * Network.clientEnergy / 100;
        g.fill(left + 187, top - 1, left + 195, top + 22, GOLD);
        g.fill(left + 188, top, left + 194, top + 21, DARK);
        g.fill(left + 188, top + 21 - h, left + 194, top + 21, BLUE);
    }

    private static void item(GuiGraphics g, Minecraft mc, ItemStack s, int x, int y) {
        g.renderItem(s, x, y);
        g.renderItemDecorations(mc.font, s, x, y);
    }
}
