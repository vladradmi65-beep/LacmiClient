package com.lacmi.client.config;

import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Stores user-defined server command shortcuts for the three server profiles.
 *
 * No server-specific commands are invented or sent automatically. Players
 * define the command strings they want to use, then invoke a shortcut
 * explicitly through /lacmi helper run.
 */
public final class ServerHelperConfig {
    private static final Set<String> SUPPORTED_PROFILES = Set.of(
            "funtime",
            "holyworld",
            "reallyworld"
    );

    private static final Pattern VALID_ALIAS = Pattern.compile(
            "[a-zA-Z0-9_-]{1,24}"
    );

    private static final Properties COMMANDS = new Properties();

    private static Path configurationFile;

    private ServerHelperConfig() {
    }

    public static void load() {
        configurationFile = MinecraftClient.getInstance()
                .runDirectory
                .toPath()
                .resolve("config")
                .resolve("lacmi-server-helpers.properties");

        COMMANDS.clear();

        try {
            Files.createDirectories(configurationFile.getParent());

            if (Files.exists(configurationFile)) {
                try (InputStream input = Files.newInputStream(configurationFile)) {
                    COMMANDS.load(input);
                }
            }
        } catch (IOException exception) {
            System.err.println(
                    "[LacmiClient] Could not load server helper config: "
                            + exception.getMessage()
            );
        }
    }

    public static boolean isSupportedProfile(String profile) {
        return profile != null
                && SUPPORTED_PROFILES.contains(profile.toLowerCase());
    }

    public static boolean setCommand(
            String profile,
            String alias,
            String command
    ) {
        String normalizedProfile = normalizeProfile(profile);
        String normalizedAlias = normalizeAlias(alias);
        String normalizedCommand = normalizeCommand(command);

        if (normalizedProfile == null
                || normalizedAlias == null
                || normalizedCommand == null) {
            return false;
        }

        COMMANDS.setProperty(
                normalizedProfile + "." + normalizedAlias,
                normalizedCommand
        );

        save();
        return true;
    }

    public static String getCommand(
            String profile,
            String alias
    ) {
        String normalizedProfile = normalizeProfile(profile);
        String normalizedAlias = normalizeAlias(alias);

        if (normalizedProfile == null || normalizedAlias == null) {
            return null;
        }

        return COMMANDS.getProperty(
                normalizedProfile + "." + normalizedAlias
        );
    }

    public static Map<String, String> getCommands(String profile) {
        String normalizedProfile = normalizeProfile(profile);

        if (normalizedProfile == null) {
            return Map.of();
        }

        String prefix = normalizedProfile + ".";
        Map<String, String> commands = new TreeMap<>();

        for (String key : COMMANDS.stringPropertyNames()) {
            if (!key.startsWith(prefix)) {
                continue;
            }

            String alias = key.substring(prefix.length());
            commands.put(alias, COMMANDS.getProperty(key));
        }

        return Map.copyOf(commands);
    }

    private static String normalizeProfile(String profile) {
        if (profile == null) {
            return null;
        }

        String normalized = profile.trim().toLowerCase();

        return SUPPORTED_PROFILES.contains(normalized)
                ? normalized
                : null;
    }

    private static String normalizeAlias(String alias) {
        if (alias == null) {
            return null;
        }

        String normalized = alias.trim().toLowerCase();

        return VALID_ALIAS.matcher(normalized).matches()
                ? normalized
                : null;
    }

    private static String normalizeCommand(String command) {
        if (command == null) {
            return null;
        }

        String normalized = command.trim();

        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1).trim();
        }

        if (normalized.isEmpty()
                || normalized.length() > 160
                || normalized.contains("\n")
                || normalized.contains("\r")) {
            return null;
        }

        return normalized;
    }

    private static void save() {
        if (configurationFile == null) {
            return;
        }

        try {
            Files.createDirectories(configurationFile.getParent());

            try (OutputStream output = Files.newOutputStream(configurationFile)) {
                COMMANDS.store(
                        output,
                        "LacmiClient server helper command profiles"
                );
            }
        } catch (IOException exception) {
            System.err.println(
                    "[LacmiClient] Could not save server helper config: "
                            + exception.getMessage()
            );
        }
    }
}
