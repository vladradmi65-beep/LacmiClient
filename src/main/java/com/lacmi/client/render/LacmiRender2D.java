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

    /** Draws a compact rounded panel with clipped corner rows. */
    public static void roundedBox(DrawContext context, int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0) return;
        int radius = Math.min(6, Math.min(width / 2, height / 2));
        if (radius <= 1) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        context.fill(x + radius, y, x + width - radius, y + height, color);
        context.fill(x, y + radius, x + radius, y + height - radius, color);
        context.fill(x + width - radius, y + radius, x + width, y + height - radius, color);

        for (int row = 0; row < radius; row++) {
            double dy = radius - row - 0.5D;
            int inset = radius - (int) Math.floor(Math.sqrt(
                    Math.max(0.0D, radius * radius - dy * dy)
            ));
            context.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            context.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, color);
        }
    }

    public static void outline(DrawContext context, int x, int y, int width, int height, int color) {
        if (width > 0 && height > 0) context.drawBorder(x, y, width, height, color);
    }

    public static void horizontalGradient(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int left,
            int right
    ) {
        if (width <= 0 || height <= 0) return;
        int segments = Math.min(24, width);
        int segmentWidth = Math.max(1, (int) Math.ceil(width / (double) segments));
        for (int segment = 0; segment < segments; segment++) {
            int startX = x + segment * segmentWidth;
            int endX = Math.min(x + width, startX + segmentWidth);
            float ratio = segments <= 1 ? 0.0F : (float) segment / (float) (segments - 1);
            context.fill(startX, y, endX, y + height, mix(left, right, ratio));
        }
    }

    /** Tiny pixel-art snowflake used by local weather and the winter theme. */
    public static void snowflake(DrawContext context, int x, int y, int size, int color) {
        if (size <= 0) return;
        int middle = size / 2;
        rect(context, x + middle, y, 1, size, color);
        rect(context, x, y + middle, size, 1, color);
        if (size >= 4) {
            rect(context, x + 1, y + 1, 1, 1, color);
            rect(context, x + size - 2, y + 1, 1, 1, color);
            rect(context, x + 1, y + size - 2, 1, 1, color);
            rect(context, x + size - 2, y + size - 2, 1, 1, color);
        }
    }

    private static int mix(int first, int second, float ratio) {
        int alpha = interpolate((first >>> 24) & 0xFF, (second >>> 24) & 0xFF, ratio);
        int red = interpolate((first >>> 16) & 0xFF, (second >>> 16) & 0xFF, ratio);
        int green = interpolate((first >>> 8) & 0xFF, (second >>> 8) & 0xFF, ratio);
        int blue = interpolate(first & 0xFF, second & 0xFF, ratio);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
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
