package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import net.minecraft.client.gui.DrawContext;

/** Seasonal accents shared by the main menu, Click GUI and HUD. */
public final class WinterThemeRenderer {
    private static long ticks;

    private WinterThemeRenderer() {
    }

    public static void tick() {
        ticks++;
    }

    public static void drawMenuDecoration(DrawContext context, int width, int height) {
        if (!ModuleManager.isEnabled("winter_theme")) return;

        for (int index = 0; index < 28; index++) {
            double seedX = fraction(Math.sin(index * 89.7D + 12.4D) * 45123.31D);
            double seedY = fraction(Math.sin(index * 19.3D + 87.1D) * 33717.13D);
            double speed = 0.18D + (index % 5) * 0.08D;
            int x = (int) (seedX * width + Math.sin(ticks * 0.018D + index) * 10.0D);
            int y = Math.floorMod((int) (seedY * (height + 24.0D) + ticks * speed),
                    Math.max(1, height + 24)) - 12;
            int size = index % 6 == 0 ? 5 : 3;
            LacmiRender2D.snowflake(context, x, y, size,
                    index % 3 == 0 ? 0xA7DDF0FF : 0x85FFFFFF);
        }
    }

    public static void drawGuiHeader(DrawContext context, int x, int y, int width) {
        if (!ModuleManager.isEnabled("winter_theme") || width <= 0) return;
        LacmiRender2D.horizontalGradient(context, x, y, width, 2, 0xFF78C9F5, 0xFFFFD98D);
        LacmiRender2D.snowflake(context, x + width - 22, y - 4, 8, 0xFFE5F5FF);
    }

    public static void drawHudAccent(DrawContext context, int x, int y) {
        if (ModuleManager.isEnabled("winter_theme")) {
            LacmiRender2D.snowflake(context, x, y, 8, 0xFFFFD98D);
        }
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
