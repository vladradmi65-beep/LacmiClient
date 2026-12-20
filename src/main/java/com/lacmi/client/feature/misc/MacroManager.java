package com.lacmi.client.feature.misc;

import com.lacmi.client.config.KeyCodeUtil;
import com.lacmi.client.core.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

/**
 * User-configured one-shot keyboard macros. Each entry sends exactly one
 * chat message or server command on the transition from key-up to key-down.
 */
public final class MacroManager {
    private static final Map<Integer, String> MACROS = new TreeMap<>();
    private static final Set<Integer> PREVIOUSLY_DOWN = new HashSet<>();
    private static Path file;

    private MacroManager() {
    }

    public static void initialize() {
        file = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("lacmi-macros.properties");
        MACROS.clear();
        PREVIOUSLY_DOWN.clear();

        Properties values = new Properties();
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (InputStream input = Files.newInputStream(file)) {
                    values.load(input);
                }
            }

            for (String key : values.stringPropertyNames()) {
                try {
                    int keyCode = Integer.parseInt(key);
                    String message = normalizeMessage(values.getProperty(key));
                    if (keyCode >= 0 && message != null) MACROS.put(keyCode, message);
                } catch (NumberFormatException ignored) {
                    // Ignore stale or malformed entries rather than failing client startup.
                }
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not load macros: " + exception.getMessage());
        }
    }

    public static boolean hasMacro(int keyCode) {
        return MACROS.containsKey(keyCode);
    }

    public static boolean setMacro(int keyCode, String message) {
        String normalized = normalizeMessage(message);
        boolean keyAlreadyUsedByModule = ModuleManager.getModules().stream()
                .anyMatch(module -> module.getKeyCode() == keyCode);
        if (keyCode < 0
                || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
                || keyAlreadyUsedByModule
                || normalized == null) return false;
        MACROS.put(keyCode, normalized);
        PREVIOUSLY_DOWN.remove(keyCode);
        save();
        return true;
    }

    public static boolean removeMacro(int keyCode) {
        if (keyCode < 0 || MACROS.remove(keyCode) == null) return false;
        PREVIOUSLY_DOWN.remove(keyCode);
        save();
        return true;
    }

    public static Map<Integer, String> getMacros() {
        return Map.copyOf(MACROS);
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.getWindow() == null) return;

        Set<Integer> downNow = new HashSet<>();
        for (int keyCode : MACROS.keySet()) {
            if (GLFW.glfwGetKey(client.getWindow().getHandle(), keyCode) == GLFW.GLFW_PRESS) {
                downNow.add(keyCode);
            }
        }

        boolean canTrigger = client.player != null
                && client.player.networkHandler != null
                && client.currentScreen == null
                && ModuleManager.isEnabled("macros");

        if (canTrigger) {
            for (int keyCode : downNow) {
                if (PREVIOUSLY_DOWN.contains(keyCode)) continue;
                String payload = MACROS.get(keyCode);
                if (payload == null) continue;

                if (payload.startsWith("/")) {
                    String command = payload.substring(1).trim();
                    if (!command.isEmpty()) {
                        client.player.networkHandler.sendChatCommand(command);
                        client.player.sendMessage(Text.literal(
                                "Lacmi Macro [" + KeyCodeUtil.display(keyCode) + "]: /" + command
                        ), true);
                    }
                } else {
                    client.player.networkHandler.sendChatMessage(payload);
                    client.player.sendMessage(Text.literal(
                            "Lacmi Macro [" + KeyCodeUtil.display(keyCode) + "] sent"
                    ), true);
                }
            }
        }

        PREVIOUSLY_DOWN.clear();
        PREVIOUSLY_DOWN.addAll(downNow);
    }

    private static String normalizeMessage(String message) {
        if (message == null) return null;
        String normalized = message.trim();
        if (normalized.isEmpty() || normalized.length() > 256
                || normalized.contains("\n") || normalized.contains("\r")) {
            return null;
        }
        return normalized;
    }

    private static void save() {
        if (file == null) return;
        Properties values = new Properties();
        MACROS.forEach((key, message) -> values.setProperty(Integer.toString(key), message));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                values.store(output, "LacmiClient keyboard macros");
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not save macros: " + exception.getMessage());
        }
    }
}
