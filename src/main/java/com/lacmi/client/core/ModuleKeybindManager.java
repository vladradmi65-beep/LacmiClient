package com.lacmi.client.core;

import com.lacmi.client.config.KeyCodeUtil;
import com.lacmi.client.feature.misc.MacroManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/** Persistent per-module keyboard bindings with edge-triggered activation. */
public final class ModuleKeybindManager {
    private static final Properties VALUES = new Properties();
    private static final Set<Integer> PREVIOUSLY_DOWN = new HashSet<>();
    private static Path file;

    private ModuleKeybindManager() {
    }

    public static void load() {
        file = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("lacmi-module-keybinds.properties");
        VALUES.clear();
        PREVIOUSLY_DOWN.clear();

        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (InputStream input = Files.newInputStream(file)) {
                    VALUES.load(input);
                }
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not load keybinds: " + exception.getMessage());
        }

        Set<Integer> claimedKeys = new HashSet<>();
        for (Module module : ModuleManager.getModules()) {
            String stored = VALUES.getProperty(module.getId());
            if (stored == null) continue;
            try {
                int keyCode = Integer.parseInt(stored);
                if (!module.isImplemented()
                        || keyCode < 0
                        || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
                        || MacroManager.hasMacro(keyCode)
                        || !claimedKeys.add(keyCode)) {
                    module.setKeyCode(-1);
                    VALUES.remove(module.getId());
                    continue;
                }
                module.setKeyCode(keyCode);
            } catch (NumberFormatException ignored) {
                module.setKeyCode(-1);
                VALUES.remove(module.getId());
            }
        }
        save();
    }

    public static boolean setBind(Module module, int keyCode) {
        if (module == null
                || !module.isImplemented()
                || keyCode < 0
                || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
                || MacroManager.hasMacro(keyCode)) {
            return false;
        }

        for (Module other : ModuleManager.getModules()) {
            if (other != module && other.getKeyCode() == keyCode) {
                other.setKeyCode(-1);
                VALUES.remove(other.getId());
            }
        }

        module.setKeyCode(keyCode);
        VALUES.setProperty(module.getId(), Integer.toString(keyCode));
        PREVIOUSLY_DOWN.remove(keyCode);
        save();
        return true;
    }

    public static void clearBind(Module module) {
        if (module == null) return;
        int oldKey = module.getKeyCode();
        module.setKeyCode(-1);
        VALUES.remove(module.getId());
        PREVIOUSLY_DOWN.remove(oldKey);
        save();
    }

    public static String getBindLabel(Module module) {
        return module == null ? "NONE" : KeyCodeUtil.display(module.getKeyCode());
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.getWindow() == null) return;

        Set<Integer> downNow = new HashSet<>();
        for (Module module : ModuleManager.getModules()) {
            int keyCode = module.getKeyCode();
            if (keyCode < 0) continue;
            if (GLFW.glfwGetKey(client.getWindow().getHandle(), keyCode) == GLFW.GLFW_PRESS) {
                downNow.add(keyCode);
            }
        }

        boolean canTrigger = client.player != null && client.currentScreen == null;
        if (canTrigger) {
            for (Module module : ModuleManager.getModules()) {
                int keyCode = module.getKeyCode();
                if (keyCode < 0 || !downNow.contains(keyCode) || PREVIOUSLY_DOWN.contains(keyCode)) {
                    continue;
                }
                if (!module.isImplemented()) continue;

                module.toggle();
                client.player.sendMessage(Text.literal(
                        "Lacmi: " + module.getName() + " " + (module.isEnabled() ? "ON" : "OFF")
                ), true);
            }
        }

        PREVIOUSLY_DOWN.clear();
        PREVIOUSLY_DOWN.addAll(downNow);
    }

    private static void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                VALUES.store(output, "LacmiClient module keybinds");
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not save keybinds: " + exception.getMessage());
        }
    }
}
