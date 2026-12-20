package com.lacmi.client.feature.player;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.text.Text;

/**
 * Runs Player category features on the client tick.
 *
 * AutoSprint follows the player's movement input, AntiAFK performs an
 * occasional jump while the player is safely standing still, and Fly enables
 * the normal Minecraft flight ability only when allowFlying is already true.
 *
 * The Fly module never grants new server permissions and never changes the
 * server's allowFlying flag.
 */
public final class PlayerFeatureController {
    private static boolean appliedAutomaticSprint;

    private static boolean enabledFlightByModule;
    private static boolean displayedFlightPermissionWarning;

    private static long antiAfkTicks;
    private static BlockPos lastAutoToolTarget;

    private PlayerFeatureController() {
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (player == null || client.world == null) {
            appliedAutomaticSprint = false;
            enabledFlightByModule = false;
            displayedFlightPermissionWarning = false;
            antiAfkTicks = 0L;
            lastAutoToolTarget = null;
            return;
        }

        if (client.currentScreen != null) {
            lastAutoToolTarget = null;
            restoreSprintState(player);
            return;
        }

        tickAutoTool(client, player);
        tickAutoSprint(client, player);
        tickAntiAfk(client, player);
        tickFly(player);
    }

    private static void tickAutoTool(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        if (!ModuleManager.isEnabled("auto_tool")
                || !client.options.attackKey.isPressed()
                || !(client.crosshairTarget instanceof BlockHitResult target)
                || target.getType() != HitResult.Type.BLOCK) {
            lastAutoToolTarget = null;
            return;
        }

        BlockPos targetPosition = target.getBlockPos();
        if (targetPosition.equals(lastAutoToolTarget)) {
            return;
        }

        BlockState targetState = client.world.getBlockState(targetPosition);
        int bestSlot = player.getInventory().selectedSlot;
        float bestSpeed = player.getInventory().getStack(bestSlot)
                .getMiningSpeedMultiplier(targetState);

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            float speed = stack.getMiningSpeedMultiplier(targetState);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }

        if (bestSlot != player.getInventory().selectedSlot) {
            player.getInventory().selectedSlot = bestSlot;
        }

        lastAutoToolTarget = targetPosition.toImmutable();
    }

    private static void tickAutoSprint(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        if (!ModuleManager.isEnabled("auto_sprint")) {
            restoreSprintState(player);
            return;
        }

        boolean onlyOnGround = ModuleManager
                .getBooleanSetting("auto_sprint", "only_on_ground")
                .map(BooleanSetting::getValue)
                .orElse(true);

        boolean pauseWhileUsingItems = ModuleManager
                .getBooleanSetting("auto_sprint", "pause_using_item")
                .map(BooleanSetting::getValue)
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

    private static void tickAntiAfk(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        if (!ModuleManager.isEnabled("anti_afk")) {
            antiAfkTicks = 0L;
            return;
        }

        int intervalMinutes = ModuleManager
                .getNumberSetting("anti_afk", "interval_minutes")
                .map(NumberSetting::getIntValue)
                .orElse(5);

        boolean onlyWhenIdle = ModuleManager
                .getBooleanSetting("anti_afk", "only_when_idle")
                .map(BooleanSetting::getValue)
                .orElse(true);

        boolean moving = client.options.forwardKey.isPressed()
                || client.options.backKey.isPressed()
                || client.options.leftKey.isPressed()
                || client.options.rightKey.isPressed()
                || client.options.jumpKey.isPressed()
                || client.options.sneakKey.isPressed();

        if (onlyWhenIdle && moving) {
            antiAfkTicks = 0L;
            return;
        }

        antiAfkTicks++;

        long requiredTicks = (long) intervalMinutes * 60L * 20L;

        if (antiAfkTicks < requiredTicks) {
            return;
        }

        if (!player.isOnGround()
                || player.isTouchingWater()
                || player.isUsingItem()
                || player.hasVehicle()
                || player.isSneaking()) {
            antiAfkTicks = requiredTicks - 20L;
            return;
        }

        player.jump();
        antiAfkTicks = 0L;

        if (client.inGameHud != null) {
            client.inGameHud.setOverlayMessage(
                    Text.literal("Lacmi AntiAFK: idle jump"),
                    false
            );
        }
    }

    private static void tickFly(ClientPlayerEntity player) {
        if (!ModuleManager.isEnabled("fly")) {
            restoreFlightState(player);
            displayedFlightPermissionWarning = false;
            return;
        }

        if (!player.getAbilities().allowFlying) {
            if (!displayedFlightPermissionWarning) {
                player.sendMessage(
                        Text.literal("Lacmi Fly: flight is available only when the server or game mode grants it."),
                        false
                );

                displayedFlightPermissionWarning = true;
            }

            return;
        }

        displayedFlightPermissionWarning = false;

        if (!player.getAbilities().flying) {
            player.getAbilities().flying = true;
            player.sendAbilitiesUpdate();
            enabledFlightByModule = true;
        }
    }

    private static void restoreSprintState(ClientPlayerEntity player) {
        if (appliedAutomaticSprint && player.isSprinting()) {
            player.setSprinting(false);
        }

        appliedAutomaticSprint = false;
    }

    private static void restoreFlightState(ClientPlayerEntity player) {
        if (enabledFlightByModule
                && player.getAbilities().allowFlying
                && player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.sendAbilitiesUpdate();
        }

        enabledFlightByModule = false;
    }
}
