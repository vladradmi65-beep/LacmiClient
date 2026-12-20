package com.lacmi.client.feature.player;

import com.lacmi.client.core.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Handles client-side player convenience features.
 *
 * This controller deliberately changes only local sprint intent. Movement
 * permissions, collision and server-side movement validation remain vanilla.
 */
public final class PlayerFeatureController {
    private static boolean appliedAutomaticSprint;

    private PlayerFeatureController() {
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (player == null) {
            appliedAutomaticSprint = false;
            return;
        }

        if (!ModuleManager.isEnabled("auto_sprint")) {
            restoreSprintState(player);
            return;
        }

        if (client.currentScreen != null) {
            restoreSprintState(player);
            return;
        }

        boolean onlyOnGround = ModuleManager
                .getBooleanSetting("auto_sprint", "only_on_ground")
                .map(setting -> setting.getValue())
                .orElse(true);

        boolean pauseWhileUsingItems = ModuleManager
                .getBooleanSetting("auto_sprint", "pause_using_item")
                .map(setting -> setting.getValue())
                .orElse(true);

        boolean movingForward = client.options.forwardKey.isPressed();
        boolean sneaking = client.options.sneakKey.isPressed() || player.isSneaking();
        boolean inWater = player.isTouchingWater();
        boolean usingItem = pauseWhileUsingItems && player.isUsingItem();
        boolean airborne = onlyOnGround && !player.isOnGround();
        boolean hungry = player.getHungerManager().getFoodLevel() <= 6;

        boolean shouldSprint = movingForward
                && !sneaking
                && !inWater
                && !usingItem
                && !airborne
                && !hungry
                && !player.hasVehicle();

        if (shouldSprint) {
            if (!player.isSprinting()) {
                player.setSprinting(true);
                appliedAutomaticSprint = true;
            }

            return;
        }

        restoreSprintState(player);
    }

    private static void restoreSprintState(ClientPlayerEntity player) {
        if (appliedAutomaticSprint && player.isSprinting()) {
            player.setSprinting(false);
        }

        appliedAutomaticSprint = false;
    }
}
