package com.lacmi.client.render;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class LacmiRender2D {
    private LacmiRender2D() {
    }

    public static void rect(DrawContext context, int x, int y, int width, int height, int color) {
        if (width > 0 && height > 0) context.fill(x, y, x + width, y + height, color);
    }

    public static void roundedBox(DrawContext context, int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0) return;
        int radius = Math.min(6, Math.min(width / 2, height / 2));
        context.fill(x + radius, y, x + width - radius, y + height, color);
        context.fill(x, y + radius, x + width, y + height - radius, color);
    }

    public static void horizontalGradient(DrawContext context, int x, int y, int width, int height, int left, int right) {
        if (width <= 0 || height <= 0) return;
        for (int offset = 0; offset < width; offset++) {
            float ratio = width <= 1 ? 0.0f : (float) offset / (float) (width - 1);
            context.fill(x + offset, y, x + offset + 1, y + height, mix(left, right, ratio));
        }
    }

    private static int mix(int first, int second, float ratio) {
        int a = interpolate((first >>> 24) & 0xFF, (second >>> 24) & 0xFF, ratio);
        int r = interpolate((first >>> 16) & 0xFF, (second >>> 16) & 0xFF, ratio);
        int g = interpolate((first >>> 8) & 0xFF, (second >>> 8) & 0xFF, ratio);
        int b = interpolate(first & 0xFF, second & 0xFF, ratio);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int interpolate(int first, int second, float ratio) {
        return Math.round(first + (second - first) * ratio);
    }

    public static void text(DrawContext context, TextRenderer renderer, String value, int x, int y, int color) {
        context.drawTextWithShadow(renderer, Text.literal(value), x, y, color);
    }

    public static void centeredText(DrawContext context, TextRenderer renderer, String value, int centerX, int y, int color) {
        context.drawCenteredTextWithShadow(renderer, Text.literal(value), centerX, y, color);
    }
}
