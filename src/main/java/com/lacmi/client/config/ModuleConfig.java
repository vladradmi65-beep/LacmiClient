package com.lacmi.client.config;

import com.lacmi.client.core.Module;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.ModeSetting;
import com.lacmi.client.setting.ModuleSetting;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persists module enabled states and all typed settings between game sessions. */
public final class ModuleConfig {
    private static final Properties VALUES = new Properties();
    private static Path file;
    private static boolean loading;

    private ModuleConfig() {
    }

    public static void load() {
        file = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("lacmi-modules.properties");
        VALUES.clear();

        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (InputStream input = Files.newInputStream(file)) {
                    VALUES.load(input);
                }
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not load module config: " + exception.getMessage());
            return;
        }

        loading = true;
        try {
            for (Module module : ModuleManager.getModules()) {
                String enabled = VALUES.getProperty(module.getId() + ".enabled");
                if (enabled != null && module.isImplemented()) {
                    module.setEnabled(Boolean.parseBoolean(enabled));
                }

                for (ModuleSetting setting : module.getSettings()) {
                    String value = VALUES.getProperty(
                            module.getId() + ".setting." + setting.getId()
                    );
                    if (value == null) continue;

                    try {
                        if (setting instanceof BooleanSetting booleanSetting) {
                            if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                                booleanSetting.setValue(Boolean.parseBoolean(value));
                            }
                        } else if (setting instanceof NumberSetting numberSetting) {
                            numberSetting.setValue(Double.parseDouble(value));
                        } else if (setting instanceof ModeSetting modeSetting) {
                            modeSetting.setValue(value);
                        }
                    } catch (NumberFormatException ignored) {
                        System.err.println("[LacmiClient] Ignoring invalid setting: "
                                + module.getId() + "." + setting.getId());
                    }
                }
            }
        } finally {
            loading = false;
        }
    }

    public static void save() {
        if (loading || file == null) return;

        Properties snapshot = new Properties();
        for (Module module : ModuleManager.getModules()) {
            snapshot.setProperty(module.getId() + ".enabled", Boolean.toString(module.isEnabled()));

            for (ModuleSetting setting : module.getSettings()) {
                String value = null;
                if (setting instanceof BooleanSetting booleanSetting) {
                    value = Boolean.toString(booleanSetting.getValue());
                } else if (setting instanceof NumberSetting numberSetting) {
                    value = Double.toString(numberSetting.getValue());
                } else if (setting instanceof ModeSetting modeSetting) {
                    value = modeSetting.getValue();
                }

                if (value != null) {
                    snapshot.setProperty(module.getId() + ".setting." + setting.getId(), value);
                }
            }
        }

        try {
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                snapshot.store(output, "LacmiClient module states and settings");
            }

            try {
                Files.move(
                        temporary,
                        file,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE
                );
            } catch (IOException atomicMoveUnavailable) {
                Files.move(
                        temporary,
                        file,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not save module config: " + exception.getMessage());
        }
    }
}
