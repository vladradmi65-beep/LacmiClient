package com.lacmi.client.config;

import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Persistent positions for the LacmiClient HUD elements.
 *
 * This configuration is intentionally separate from Minecraft's options
 * file so moving a Lacmi overlay never changes the user's vanilla settings.
 */
public final class HudConfig {
    private static final Properties VALUES = new Properties();

    private static Path file;

    private HudConfig() {
    }

    public static void load() {
        file = MinecraftClient.getInstance()
                .runDirectory
                .toPath()
                .resolve("config")
                .resolve("lacmi-client-hud.properties");

        VALUES.clear();

        try {
            Files.createDirectories(file.getParent());

            if (Files.exists(file)) {
                try (InputStream input = Files.newInputStream(file)) {
                    VALUES.load(input);
                }
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not load HUD config: " + exception.getMessage());
        }
    }

    public static int getX(String id, int fallback) {
        return getInt(id + ".x", fallback);
    }

    public static int getY(String id, int fallback) {
        return getInt(id + ".y", fallback);
    }

    private static int getInt(String key, int fallback) {
        try {
            return Integer.parseInt(VALUES.getProperty(key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static boolean setPosition(String id, int x, int y) {
        if (!isKnownHudElement(id)) {
            return false;
        }

        VALUES.setProperty(id + ".x", Integer.toString(Math.max(0, x)));
        VALUES.setProperty(id + ".y", Integer.toString(Math.max(0, y)));
        save();
        return true;
    }

    public static void reset() {
        VALUES.clear();
        save();
    }

    private static boolean isKnownHudElement(String id) {
        return "watermark".equals(id)
                || "fps".equals(id)
                || "coords".equals(id)
                || "totems".equals(id)
                || "target".equals(id)
                || "armor".equals(id)
                || "inventory".equals(id)
                || "potions".equals(id)
                || "cooldowns".equals(id);
    }

    private static void save() {
        if (file == null) {
            return;
        }

        try {
            Files.createDirectories(file.getParent());

            try (OutputStream output = Files.newOutputStream(file)) {
                VALUES.store(output, "LacmiClient HUD positions");
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not save HUD config: " + exception.getMessage());
        }
    }
}
