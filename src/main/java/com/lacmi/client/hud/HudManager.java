package com.lacmi.client.hud;

import com.lacmi.client.config.HudConfig;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.render.WinterThemeRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;

/**
 * LacmiClient HUD widgets. Each widget has an independent module switch and
 * a saved position managed by /lacmi hud set.
 */
public final class HudManager {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private HudManager() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();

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
        if (ModuleManager.isEnabled("target_hud")) {
            drawTargetHud(context, client);
        }
        if (ModuleManager.isEnabled("armor_hud")) {
            drawArmorHud(context, client);
        }
        if (ModuleManager.isEnabled("inventory_hud")) {
            drawInventoryHud(context, client);
        }
        if (ModuleManager.isEnabled("potion_hud")) {
            drawPotionHud(context, client);
        }
        if (ModuleManager.isEnabled("cooldown_hud")) {
            drawCooldownHud(context, client);
        }
    }

    private static void drawWatermark(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("watermark", 8);
        int y = HudConfig.getY("watermark", 8);

        int ping = -1;
        if (client.player.networkHandler != null) {
            var playerListEntry = client.player.networkHandler.getPlayerListEntry(client.player.getUuid());
            if (playerListEntry != null) {
                ping = playerListEntry.getLatency();
            }
        }

        String networkStats = client.getCurrentFps() + " FPS  |  "
                + (ping >= 0 ? ping + " ms" : "-- ms");

        LacmiRender2D.roundedBox(context, x, y, 228, 27, 0xE51B2030);
        LacmiRender2D.roundedBox(context, x + 4, y + 5, 17, 17, 0xFF758BFA);
        LacmiRender2D.centeredText(context, client.textRenderer, "L", x + 12, y + 9, 0xFFFFFFFF);
        LacmiRender2D.text(context, client.textRenderer, "LACMI", x + 27, y + 5, 0xFFFFFFFF);
        LacmiRender2D.text(context, client.textRenderer, "CLIENT", x + 27, y + 16, 0xFFB9C2D8);
        LacmiRender2D.text(context, client.textRenderer, networkStats, x + 92, y + 9, 0xFFE8ECF7);
        WinterThemeRenderer.drawHudAccent(context, x + 210, y + 9);
    }

    private static void drawFps(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("fps", 8);
        int y = HudConfig.getY("fps", 38);
        String value = "FPS  " + client.getCurrentFps();

        drawTextPanel(context, client, value, x, y, 20, 0xFFE8ECF7);
    }

    private static void drawCoordinates(DrawContext context, MinecraftClient client) {
        BlockPos position = client.player.getBlockPos();
        String value = "XYZ  " + position.getX() + " " + position.getY() + " " + position.getZ();

        drawTextPanel(
                context, client, value,
                HudConfig.getX("coords", 8),
                HudConfig.getY("coords", 63),
                20, 0xFFE8ECF7
        );
    }

    private static void drawTotemCounter(DrawContext context, MinecraftClient client) {
        int totems = countItem(client.player.getInventory(), Items.TOTEM_OF_UNDYING);
        String value = "TOTEMS  " + totems;

        drawTextPanel(
                context, client, value,
                HudConfig.getX("totems", 8),
                HudConfig.getY("totems", 88),
                20, 0xFFFFD88A
        );
    }

    private static void drawTargetHud(DrawContext context, MinecraftClient client) {
        if (!(client.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || target == client.player
                || !target.isAlive()) {
            return;
        }

        int x = HudConfig.getX("target", 8);
        int y = HudConfig.getY("target", 116);
        int width = 190;
        double maxHealth = Math.max(1.0D, target.getMaxHealth());
        double health = Math.max(0.0D, Math.min(maxHealth, target.getHealth()));
        double healthRatio = health / maxHealth;
        double distance = client.player.distanceTo(target);

        String targetName = target.getName().getString();
        if (client.textRenderer.getWidth(targetName) > 166) {
            targetName = client.textRenderer.trimToWidth(targetName, 160) + "...";
        }

        LacmiRender2D.roundedBox(context, x, y, width, 54, 0xE51B2030);
        LacmiRender2D.text(context, client.textRenderer, "TARGET", x + 9, y + 6, 0xFF8EA2FF);
        LacmiRender2D.text(context, client.textRenderer, targetName, x + 9, y + 19, 0xFFFFFFFF);

        String stats = String.format(Locale.ROOT, "%.1f HP  |  %.1fm", health, distance);
        LacmiRender2D.text(context, client.textRenderer, stats, x + 9, y + 34, 0xFFB9C2D8);

        context.fill(x + 9, y + 47, x + width - 9, y + 51, 0xFF39445A);
        int fillWidth = (int) Math.round((width - 18) * healthRatio);
        if (fillWidth > 0) {
            context.fill(x + 9, y + 47, x + 9 + fillWidth, y + 51, 0xFF78D69A);
        }
    }

    private static void drawArmorHud(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("armor", Math.max(8, (context.getScaledWindowWidth() - 100) / 2));
        int y = HudConfig.getY("armor", context.getScaledWindowHeight() - 31);

        LacmiRender2D.roundedBox(context, x, y, 100, 27, 0xD91B2030);
        for (int index = 0; index < ARMOR_SLOTS.length; index++) {
            ItemStack stack = client.player.getEquippedStack(ARMOR_SLOTS[index]);
            int itemX = x + 8 + index * 21;
            int itemY = y + 5;

            if (!stack.isEmpty()) {
                context.drawItem(stack, itemX, itemY);
                context.drawStackOverlay(client.textRenderer, stack, itemX, itemY);
            } else {
                LacmiRender2D.roundedBox(context, itemX + 2, itemY + 3, 12, 10, 0xFF303A50);
            }
        }
    }

    private static void drawInventoryHud(DrawContext context, MinecraftClient client) {
        PlayerInventory inventory = client.player.getInventory();
        String value = "TOT " + countItem(inventory, Items.TOTEM_OF_UNDYING)
                + "  PEARL " + countItem(inventory, Items.ENDER_PEARL)
                + "  GAP " + countItem(inventory, Items.GOLDEN_APPLE)
                + "  EGAP " + countItem(inventory, Items.ENCHANTED_GOLDEN_APPLE);

        drawTextPanel(
                context, client, value,
                HudConfig.getX("inventory", 8),
                HudConfig.getY("inventory", 176),
                20, 0xFFE8ECF7
        );
    }

    private static void drawPotionHud(DrawContext context, MinecraftClient client) {
        int x = HudConfig.getX("potions", 8);
        int y = HudConfig.getY("potions", 202);
        int rows = Math.min(5, client.player.getStatusEffects().size());
        int height = Math.max(22, rows * 13 + 9);

        LacmiRender2D.roundedBox(context, x, y, 190, height, 0xD91B2030);

        if (rows == 0) {
            LacmiRender2D.text(context, client.textRenderer, "POTIONS  NONE", x + 8, y + 7, 0xFF9BA7BF);
            return;
        }

        int row = 0;
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            if (row >= 5) {
                break;
            }

            String name = effect.getEffectType().value().getName().getString();
            int seconds = effect.getDuration() < 0 ? -1 : effect.getDuration() / 20;
            String duration = seconds < 0 ? "∞" : seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
            String line = name + " " + (effect.getAmplifier() + 1) + "  " + duration;

            if (client.textRenderer.getWidth(line) > 174) {
                line = client.textRenderer.trimToWidth(line, 168) + "...";
            }

            LacmiRender2D.text(context, client.textRenderer, line, x + 8, y + 6 + row * 13, 0xFFE8ECF7);
            row++;
        }
    }

    private static void drawCooldownHud(DrawContext context, MinecraftClient client) {
        var cooldowns = client.player.getItemCooldownManager();
        boolean pearlCooling = cooldowns.isCoolingDown(Items.ENDER_PEARL.getDefaultStack());
        boolean windCooling = cooldowns.isCoolingDown(Items.WIND_CHARGE.getDefaultStack());
        boolean shieldCooling = cooldowns.isCoolingDown(Items.SHIELD.getDefaultStack());

        String value = "PEARL " + (pearlCooling ? "CD" : "READY")
                + "  WIND " + (windCooling ? "CD" : "READY")
                + "  SHIELD " + (shieldCooling ? "CD" : "READY");

        drawTextPanel(
                context, client, value,
                HudConfig.getX("cooldowns", 8),
                HudConfig.getY("cooldowns", 284),
                20, 0xFFB8C5E0
        );
    }

    private static void drawTextPanel(
            DrawContext context,
            MinecraftClient client,
            String value,
            int x,
            int y,
            int height,
            int color
    ) {
        int width = client.textRenderer.getWidth(value) + 16;
        LacmiRender2D.roundedBox(context, x, y, width, height, 0xD91B2030);
        LacmiRender2D.text(context, client.textRenderer, value, x + 8, y + 6, color);
    }

    private static int countItem(PlayerInventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isOf(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
