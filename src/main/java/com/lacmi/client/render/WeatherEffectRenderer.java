package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;

import java.util.Random;

/**
 * World-space Ambience weather. All effects are emitted as native 3D Minecraft
 * particles around the local player; there is deliberately no 2D screen overlay.
 */
public final class WeatherEffectRenderer {
    private static final Random RANDOM = new Random();
    private static long ticks;

    private WeatherEffectRenderer() {
    }

    public static void tick(MinecraftClient client) {
        ticks++;

        if (!ModuleManager.isEnabled("ambience")
                || client.player == null
                || client.world == null
                || ticks % 2L != 0L) {
            return;
        }

        String mode = getCurrentMode();
        if ("OFF".equals(mode)) {
            return;
        }

        double intensity = ModuleManager.getNumberSetting("ambience", "intensity")
                .map(NumberSetting::getValue)
                .orElse(1.0D);

        switch (mode) {
            case "SNOW" -> spawnSnow(client, intensity, false);
            case "BLIZZARD" -> spawnSnow(client, intensity, true);
            case "RAIN" -> spawnRain(client, intensity, false);
            case "THUNDER" -> spawnRain(client, intensity, true);
            default -> {
            }
        }
    }

    public static String getCurrentMode() {
        if (!ModuleManager.isEnabled("ambience")) {
            return "OFF";
        }

        return ModuleManager.getModeSetting("ambience", "weather_mode")
                .map(setting -> setting.getValue())
                .orElse("OFF");
    }

    public static long getTicks() {
        return ticks;
    }

    private static void spawnSnow(
            MinecraftClient client,
            double intensity,
            boolean blizzard
    ) {
        int baseCount = blizzard ? 9 : 4;
        int count = Math.max(1, Math.min(20, (int) Math.round(baseCount * intensity)));
        double windStrength = blizzard ? 0.085D : 0.018D;

        for (int index = 0; index < count; index++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            double radius = 3.0D + RANDOM.nextDouble() * (blizzard ? 10.0D : 7.0D);
            double x = client.player.getX() + Math.cos(angle) * radius;
            double y = client.player.getY() + 3.0D + RANDOM.nextDouble() * 7.0D;
            double z = client.player.getZ() + Math.sin(angle) * radius;
            double gust = 0.4D + RANDOM.nextDouble();

            double velocityX = Math.sin((ticks * 0.035D) + angle) * windStrength * gust;
            double velocityZ = Math.cos((ticks * 0.027D) + angle) * windStrength * gust;

            client.world.addParticle(
                    ParticleTypes.SNOWFLAKE,
                    x, y, z,
                    velocityX, blizzard ? -0.055D : -0.025D, velocityZ
            );
        }
    }

    private static void spawnRain(
            MinecraftClient client,
            double intensity,
            boolean thunder
    ) {
        int baseCount = thunder ? 15 : 9;
        int count = Math.max(2, Math.min(28, (int) Math.round(baseCount * intensity)));

        for (int index = 0; index < count; index++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            double radius = 3.0D + RANDOM.nextDouble() * 9.0D;
            double x = client.player.getX() + Math.cos(angle) * radius;
            double y = client.player.getY() + 4.0D + RANDOM.nextDouble() * 7.0D;
            double z = client.player.getZ() + Math.sin(angle) * radius;

            double wind = thunder ? 0.045D : 0.012D;
            double velocityX = Math.sin(ticks * 0.03D + angle) * wind;
            double velocityZ = Math.cos(ticks * 0.025D + angle) * wind;

            client.world.addParticle(
                    ParticleTypes.RAIN,
                    x, y, z,
                    velocityX, -0.25D, velocityZ
            );
        }

        // A few world-space sparks provide a subtle storm cue without a flat flash overlay.
        if (thunder && ticks % 48L == 0L) {
            for (int index = 0; index < 5; index++) {
                double x = client.player.getX() + (RANDOM.nextDouble() - 0.5D) * 12.0D;
                double y = client.player.getY() + 2.0D + RANDOM.nextDouble() * 5.0D;
                double z = client.player.getZ() + (RANDOM.nextDouble() - 0.5D) * 12.0D;

                client.world.addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        x, y, z,
                        (RANDOM.nextDouble() - 0.5D) * 0.08D,
                        RANDOM.nextDouble() * 0.06D,
                        (RANDOM.nextDouble() - 0.5D) * 0.08D
                );
            }
        }
    }
}
