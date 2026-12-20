package com.lacmi.client.feature.pve;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Informational PVE helpers.
 *
 * These features inspect the player's own inventory, health and nearby crop
 * states. They do not break blocks, move items or send automated interactions.
 */
public final class PveFeatureController {
    private static final int DURABILITY_CHECK_INTERVAL = 100;
    private static final int CROP_SCAN_INTERVAL = 100;

    private static int durabilityTimer;
    private static String lastDurabilityAlert;
    private static int cropScanTimer;
    private static boolean wasLowHealth;
    private static boolean wasLowFood;
    private static int lastMatureCropCount = -1;

    private PveFeatureController() {
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (player == null || client.world == null || client.currentScreen != null) {
            resetTransientState();
            return;
        }

        tickDurabilityAlert(client, player);
        tickLowHealthAlert(client, player);
        tickFoodAlert(client, player);
        tickCropAdvisor(client, player);
    }

    private static void tickDurabilityAlert(MinecraftClient client, ClientPlayerEntity player) {
        if (!ModuleManager.isEnabled("durability_alert")) {
            durabilityTimer = 0;
            lastDurabilityAlert = null;
            return;
        }

        durabilityTimer++;
        if (durabilityTimer < DURABILITY_CHECK_INTERVAL) {
            return;
        }

        durabilityTimer = 0;

        double threshold = ModuleManager
                .getNumberSetting("durability_alert", "threshold")
                .map(NumberSetting::getValue)
                .orElse(20.0D);

        ItemStack criticalStack = null;
        double lowestRemainingPercent = 100.0D;

        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);

            if (stack.isEmpty() || !stack.isDamageable() || stack.getMaxDamage() <= 0) {
                continue;
            }

            double remainingPercent = 100.0D
                    * (stack.getMaxDamage() - stack.getDamage())
                    / stack.getMaxDamage();

            if (remainingPercent < lowestRemainingPercent) {
                lowestRemainingPercent = remainingPercent;
                criticalStack = stack;
            }
        }

        // Armor and offhand equipment are not part of the main inventory list.
        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            ItemStack stack = player.getEquippedStack(equipmentSlot);

            if (stack.isEmpty() || !stack.isDamageable() || stack.getMaxDamage() <= 0) {
                continue;
            }

            double remainingPercent = 100.0D
                    * (stack.getMaxDamage() - stack.getDamage())
                    / stack.getMaxDamage();

            if (remainingPercent < lowestRemainingPercent) {
                lowestRemainingPercent = remainingPercent;
                criticalStack = stack;
            }
        }

        if (criticalStack != null && lowestRemainingPercent <= threshold) {
            String itemName = criticalStack.getName().getString();
            if (!itemName.equals(lastDurabilityAlert)) {
                showOverlay(client, "Lacmi: " + itemName
                        + " durability " + Math.round(lowestRemainingPercent) + "%");
                lastDurabilityAlert = itemName;
            }
        } else {
            lastDurabilityAlert = null;
        }
    }

    private static void tickLowHealthAlert(MinecraftClient client, ClientPlayerEntity player) {
        if (!ModuleManager.isEnabled("low_health_alert")) {
            wasLowHealth = false;
            return;
        }

        double threshold = ModuleManager
                .getNumberSetting("low_health_alert", "threshold")
                .map(NumberSetting::getValue)
                .orElse(8.0D);

        boolean lowHealth = player.getHealth() <= threshold;

        if (lowHealth && !wasLowHealth) {
            showOverlay(client, "Lacmi: low health — " + Math.round(player.getHealth()) + " HP");
        }

        wasLowHealth = lowHealth;
    }

    private static void tickFoodAlert(MinecraftClient client, ClientPlayerEntity player) {
        if (!ModuleManager.isEnabled("food_alert")) {
            wasLowFood = false;
            return;
        }

        int threshold = ModuleManager
                .getNumberSetting("food_alert", "threshold")
                .map(NumberSetting::getIntValue)
                .orElse(8);

        int foodLevel = player.getHungerManager().getFoodLevel();
        boolean lowFood = foodLevel <= threshold;

        if (lowFood && !wasLowFood) {
            showOverlay(client, "Lacmi: hunger is low — " + foodLevel + "/20");
        }

        wasLowFood = lowFood;
    }

    private static void tickCropAdvisor(MinecraftClient client, ClientPlayerEntity player) {
        if (!ModuleManager.isEnabled("crop_advisor")) {
            cropScanTimer = 0;
            lastMatureCropCount = -1;
            return;
        }

        cropScanTimer++;
        if (cropScanTimer < CROP_SCAN_INTERVAL) {
            return;
        }

        cropScanTimer = 0;

        int range = ModuleManager
                .getNumberSetting("crop_advisor", "range")
                .map(NumberSetting::getIntValue)
                .orElse(6);

        int matureCropCount = countMatureCrops(client, player.getBlockPos(), range);

        if (matureCropCount > 0 && matureCropCount != lastMatureCropCount) {
            showOverlay(client, "Lacmi: mature crops nearby — " + matureCropCount);
        }

        lastMatureCropCount = matureCropCount;
    }

    private static int countMatureCrops(MinecraftClient client, BlockPos center, int range) {
        int matureCrops = 0;

        for (int x = -range; x <= range; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -range; z <= range; z++) {
                    BlockPos position = center.add(x, y, z);
                    BlockState state = client.world.getBlockState(position);

                    if (state.getBlock() instanceof CropBlock cropBlock
                            && cropBlock.isMature(state)) {
                        matureCrops++;
                    }
                }
            }
        }

        return matureCrops;
    }

    private static void showOverlay(MinecraftClient client, String message) {
        if (client.inGameHud != null) {
            client.inGameHud.setOverlayMessage(Text.literal(message), false);
        }
    }

    private static void resetTransientState() {
        durabilityTimer = 0;
        cropScanTimer = 0;
        wasLowHealth = false;
        wasLowFood = false;
        lastMatureCropCount = -1;
        lastDurabilityAlert = null;
    }
}
