package dev.ninerealms.client;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.neoforged.fml.loading.FMLPaths;

/** Client options, kept in config/ninerealms.properties. */
final class Settings {
    static boolean shake = true, dark = true;
    static float side = -1f;

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("ninerealms.properties"); }

    static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file())) {
            p.load(in);
            shake = Boolean.parseBoolean(p.getProperty("shake", "true"));
            dark = Boolean.parseBoolean(p.getProperty("dark", "true"));
            side = "right".equals(p.getProperty("shoulder")) ? 1f : -1f;
            Effects.zoom = Math.floorMod(Integer.parseInt(p.getProperty("zoom", "1")), 3);
        } catch (IOException | NumberFormatException ignored) {
            // a broken file just means defaults
        }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("shake", String.valueOf(shake));
        p.setProperty("dark", String.valueOf(dark));
        p.setProperty("shoulder", side < 0 ? "left" : "right");
        p.setProperty("zoom", String.valueOf(Effects.zoom));
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, null);
        } catch (IOException ignored) {
            // settings still apply for this session
        }
    }
}
