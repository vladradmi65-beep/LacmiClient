package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.particle.ParticleTypes;

import java.util.Random;

/**
 * Client-side weather effects for Ambience.
 * Snow and blizzard emit vanilla snowflake particles around the local player;
 * every weather mode also has a 2D overlay drawn with LacmiRender2D.
 * Server weather and Minecraft video settings are not modified.
 */
public final class WeatherEffectRenderer {
    private static final Random RANDOM = new Random(0x1AC11L);
    private static final int MAX_SCREEN_PARTICLES = 220;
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
        if (!"SNOW".equals(mode) && !"BLIZZARD".equals(mode)) return;

        double intensity = ModuleManager.getNumberSetting("ambience", "intensity")
                .map(NumberSetting::getValue).orElse(1.0D);
        int baseCount = "BLIZZARD".equals(mode) ? 5 : 2;
        int count = Math.max(1, Math.min(10, (int) Math.round(baseCount * intensity)));
        double wind = "BLIZZARD".equals(mode) ? 0.055D : 0.012D;

        for (int index = 0; index < count; index++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            double radius = 4.0D + RANDOM.nextDouble() * 8.0D;
            double x = client.player.getX() + Math.cos(angle) * radius;
            double y = client.player.getY() + 3.0D + RANDOM.nextDouble() * 6.0D;
            double z = client.player.getZ() + Math.sin(angle) * radius;
            double gust = 0.5D + RANDOM.nextDouble();
            double velocityX = Math.sin(ticks * 0.025D) * wind * gust;
            double velocityZ = Math.cos(ticks * 0.019D) * wind * gust;

            client.world.addParticle(
                    ParticleTypes.SNOWFLAKE,
                    x, y, z,
                    velocityX, -0.035D, velocityZ
            );
        }
    }

    public static void render(DrawContext context, MinecraftClient client) {
        if (client.player == null || client.world == null
                || !ModuleManager.isEnabled("ambience")) return;

        String mode = getCurrentMode();
        if ("OFF".equals(mode)) return;

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        double intensity = ModuleManager.getNumberSetting("ambience", "intensity")
                .map(NumberSetting::getValue).orElse(1.0D);

        switch (mode) {
            case "SNOW" -> drawSnow(context, width, height, intensity, 0.35D, false);
            case "BLIZZARD" -> {
                context.fill(0, 0, width, height, 0x12DCEEFF);
                drawSnow(context, width, height, intensity, 2.8D, true);
            }
            case "RAIN" -> drawRain(context, width, height, intensity, false);
            case "THUNDER" -> drawRain(context, width, height, intensity, true);
            default -> {
            }
        }
    }

    public static String getCurrentMode() {
        if (!ModuleManager.isEnabled("ambience")) return "OFF";
        return ModuleManager.getModeSetting("ambience", "weather_mode")
                .map(setting -> setting.getValue()).orElse("OFF");
    }

    public static long getTicks() {
        return ticks;
    }

    private static void drawSnow(
            DrawContext context,
            int width,
            int height,
            double intensity,
            double windStrength,
            boolean blizzard
    ) {
        int count = Math.max(20, Math.min(MAX_SCREEN_PARTICLES,
                (int) Math.round((blizzard ? 150.0D : 72.0D) * intensity)));
        double time = ticks;
        int color = blizzard ? 0xCFEFFFFF : 0xBFEAF7FF;

        for (int index = 0; index < count; index++) {
            double seedX = fraction(Math.sin(index * 127.1D + 19.19D) * 43758.5453D);
            double seedY = fraction(Math.sin(index * 269.5D + 73.73D) * 24634.6345D);
            double speed = 0.20D + fraction(index * 0.61803398875D) * (blizzard ? 1.5D : 0.65D);
            double phase = index * 0.91D;

            int y = Math.floorMod((int) (seedY * (height + 32.0D)
                    + time * speed * (blizzard ? 2.4D : 1.0D)), height + 32) - 16;
            double drift = Math.sin(time * (blizzard ? 0.035D : 0.018D) + phase)
                    * (blizzard ? 22.0D : 7.0D);
            double wind = time * windStrength * (0.25D + (index % 5) * 0.12D);
            int x = Math.floorMod((int) (seedX * (width + 36.0D) + drift + wind), width + 36) - 18;
            int size = blizzard && index % 7 == 0 ? 5 : (index % 4 == 0 ? 4 : 3);

            LacmiRender2D.snowflake(context, x, y, size, color);
        }
    }

    private static void drawRain(
            DrawContext context,
            int width,
            int height,
            double intensity,
            boolean thunder
    ) {
        if (thunder) context.fill(0, 0, width, height, 0x10101B33);

        int count = Math.max(30, Math.min(200, (int) Math.round(120.0D * intensity)));
        for (int index = 0; index < count; index++) {
            double seedX = fraction(Math.sin(index * 81.13D + 17.0D) * 19341.171D);
            double seedY = fraction(Math.sin(index * 17.71D + 91.0D) * 31817.217D);
            int y = Math.floorMod((int) (seedY * (height + 30.0D)
                    + ticks * (thunder ? 19.0D : 14.0D)), height + 30) - 15;
            int x = Math.floorMod((int) (seedX * (width + 20.0D) - ticks * 0.7D), width + 20) - 10;
            int color = thunder ? 0x789DCBFF : 0x729CC9EE;
            LacmiRender2D.rect(context, x, y, 1, 7, color);
            LacmiRender2D.rect(context, x - 2, y + 6, 1, 4, color);
        }

        if (thunder && ticks % 360L < 2L) context.fill(0, 0, width, height, 0x25E9F2FF);
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
