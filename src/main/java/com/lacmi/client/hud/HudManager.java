package com.lacmi.client.hud;

import com.lacmi.client.config.HudConfig;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.render.WeatherEffectRenderer;
import com.lacmi.client.render.WinterThemeRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

/**
 * Renders LacmiClient overlays using the project's own drawing facade.
 *
 * All elements are optional modules and each element has an independently
 * saved position that can be changed with the /lacmi hud command.
 */
public final class HudManager {
    private HudManager() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();

        WeatherEffectRenderer.render(context, client);

        if (client.player == null || client.options.hudHidden) {
            return;
        }

        if (ModuleManager.isEnabled("watermark")) {
            drawWatermark(context, client);
        }

        if (ModuleManager.isEnabled("fps")) {
            drawFps(context, client);
        }

        if (ModuleManager.isEnabled("coordinates")) {
            drawCoordinates(context, client);
        }

        if (ModuleManager.isEnabled("totem_counter")) {
            drawTotemCounter(context, client);
        }
    }

    private static void drawWatermark(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("watermark", 8);
        int y = HudConfig.getY("watermark", 8);

        LacmiRender2D.roundedBox(context, x, y, 148, 25, 0xD91B2030);
        LacmiRender2D.roundedBox(context, x + 4, y + 4, 17, 17, 0xFF758BFA);
        LacmiRender2D.centeredText(context, client.textRenderer, "L", x + 12, y + 8, 0xFFFFFFFF);
        LacmiRender2D.text(context, client.textRenderer, "LACMI", x + 27, y + 5, 0xFFFFFFFF);
        LacmiRender2D.text(context, client.textRenderer, "CLIENT", x + 27, y + 15, 0xFFB9C2D8);
        WinterThemeRenderer.drawHudAccent(context, x + 132, y + 8);
    }

    private static void drawFps(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("fps", 8);
        int y = HudConfig.getY("fps", 38);
        String value = "FPS  " + client.getCurrentFps();

        LacmiRender2D.roundedBox(
                context,
                x,
                y,
                client.textRenderer.getWidth(value) + 16,
                20,
                0xD91B2030
        );

        LacmiRender2D.text(context, client.textRenderer, value, x + 8, y + 6, 0xFFE8ECF7);
    }

    private static void drawCoordinates(DrawContext context, MinecraftClient client) {
        if (client.player == null) {
            return;
        }

        int x = HudConfig.getX("coords", 8);
        int y = HudConfig.getY("coords", 63);
        BlockPos position = client.player.getBlockPos();

        String value = "XYZ  "
                + position.getX()
                + " "
                + position.getY()
                + " "
                + position.getZ();

        LacmiRender2D.roundedBox(
                context,
                x,
                y,
                client.textRenderer.getWidth(value) + 16,
                20,
                0xD91B2030
        );

        LacmiRender2D.text(context, client.textRenderer, value, x + 8, y + 6, 0xFFE8ECF7);
    }

    private static void drawTotemCounter(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("totems", 8);
        int y = HudConfig.getY("totems", 88);
        int totemCount = countTotems(client.player.getInventory());

        String value = "TOTEMS  " + totemCount;

        LacmiRender2D.roundedBox(
                context,
                x,
                y,
                client.textRenderer.getWidth(value) + 16,
                20,
                0xD91B2030
        );

        LacmiRender2D.text(context, client.textRenderer, value, x + 8, y + 6, 0xFFFFD88A);
    }

    private static int countTotems(PlayerInventory inventory) {
        int total = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
                total += stack.getCount();
            }
        }

        return total;
    }
}
