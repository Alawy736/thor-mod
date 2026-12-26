package dev.ninerealms.client;

import dev.ninerealms.Network;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Character summary, abilities and camera settings. */
final class ThorMenu extends Screen {
    private static final KeyMapping OPEN = new KeyMapping("key.ninerealms.menu", GLFW.GLFW_KEY_K,
            "key.categories.ninerealms");
    private static final String[] ZOOMS = {"قريبة", "متوسطة", "بعيدة"};

    static void init(IEventBus bus) {
        Settings.load();
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OPEN));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            while (OPEN.consumeClick()) Minecraft.getInstance().setScreen(new ThorMenu(null));
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> {
            if (e.getScreen() instanceof PauseScreen pause && pause.showsPauseMenu())
                e.addListener(Button.builder(Component.literal("قائمة ثور"),
                        b -> Minecraft.getInstance().setScreen(new ThorMenu(pause))).bounds(8, 8, 90, 20).build());
        });
    }

    private final Screen parent;

    private ThorMenu(Screen parent) {
        super(Component.literal("رعد العوالم التسعة"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 + 10, y = 45;
        option(x, y, "الكاميرا: " + ZOOMS[Effects.zoom], () -> Effects.zoom = (Effects.zoom + 1) % 3);
        option(x, y + 24, "جهة الكتف: " + (Settings.side > 0 ? "يمين" : "يسار"), () -> Settings.side = -Settings.side);
        option(x, y + 48, "اهتزاز الكاميرا: " + (Settings.shake ? "تشغيل" : "إيقاف"), () -> Settings.shake = !Settings.shake);
        option(x, y + 72, "الأجواء الداكنة: " + (Settings.dark ? "تشغيل" : "إيقاف"), () -> Settings.dark = !Settings.dark);
        addRenderableWidget(Button.builder(Component.literal("تغيير الأزرار"),
                b -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options))).bounds(x, y + 96, 140, 20).build());
        addRenderableWidget(Button.builder(Component.literal("متابعة"), b -> onClose())
                .bounds(x, y + 128, 140, 20).build());
    }

    private void option(int x, int y, String label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            change.run();
            Settings.save();
            rebuildWidgets();
        }).bounds(x, y, 140, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, title, width / 2, 18, 0xFF8FC6FF);
        var p = minecraft.player;
        if (p == null) return;
        String[] lines = {
            "الصحة: " + (int) p.getHealth() + " / " + (int) p.getMaxHealth(),
            "طاقة البرق: " + Network.clientEnergy + " / 100",
            "الدفاع: " + p.getArmorValue(),
            "صاعقة (25 طاقة): زر G",
            "انفجار رعدي (40): زر H",
            "مراوغة (10): زر X",
            "درع البرق (30): زر B",
            "العاصفة النهائية (80): زر C",
            "استدعاء السلاح: R  |  الطيران: V"
        };
        for (int i = 0; i < lines.length; i++)
            g.drawString(font, lines[i], width / 2 - 170, 48 + i * 14, 0xFFD5DDE8);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return true; }
}
