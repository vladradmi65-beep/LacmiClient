package com.lacmi.client.config;

import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class HudConfig {
    private static final Properties VALUES = new Properties();
    private static Path file;

    private HudConfig() {
    }

    public static void load() {
        file = MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("lacmi-client-hud.properties");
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

    public static void setPosition(String id, int x, int y) {
        if (!id.equals("watermark") && !id.equals("fps") && !id.equals("coords")) return;
        VALUES.setProperty(id + ".x", Integer.toString(Math.max(0, x)));
        VALUES.setProperty(id + ".y", Integer.toString(Math.max(0, y)));
        save();
    }

    public static void reset() {
        VALUES.clear();
        save();
    }

    private static void save() {
        if (file == null) return;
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
