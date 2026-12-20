package com.lacmi.client.feature.pve;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Objects;

/**
 * Handles the resource-focused modules in the PVE category.
 *
 * AutoMine operates on the block under the crosshair, AutoFarm searches for
 * visible mature vanilla crops and optionally replants them, and Nuker works
 * through a small, user-configured area around the selected block.
 *
 * Every target is checked against the player's reach and a world raycast.
 * The controller does not send raw packets or bypass normal block interaction
 * checks; it delegates block breaking and placement to Minecraft's regular
 * ClientPlayerInteractionManager.
 */
public final class ResourceAutomationController {
    private static final double DEFAULT_INTERACTION_RANGE = 5.0D;
    private static final int REPLANT_RETRY_INTERVAL = 10;

    private static BlockPos currentBreakingPosition;
    private static String currentBreakingModule;

    private static BlockPos currentFarmTarget;
    private static Item currentFarmSeed;
    private static PendingReplant pendingReplant;
    private static int replantRetryTicks;
    private static int replantAttempts;

    private ResourceAutomationController() {
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null
                || client.world == null
                || client.interactionManager == null
                || client.currentScreen != null) {
            clearRuntimeState(client);
            return;
        }

        if (ModuleManager.isEnabled("auto_farm")) {
            stopBreakingWhenModuleChanges(client, "auto_farm");
            tickAutoFarm(client);
            return;
        }

        pendingReplant = null;
        currentFarmTarget = null;
        currentFarmSeed = null;
        replantRetryTicks = 0;

        if (ModuleManager.isEnabled("nuker")) {
            stopBreakingWhenModuleChanges(client, "nuker");
            tickNuker(client);
            return;
        }

        if (ModuleManager.isEnabled("auto_mine")) {
            stopBreakingWhenModuleChanges(client, "auto_mine");
            tickAutoMine(client);
            return;
        }

        stopBlockBreaking(client);
        currentBreakingModule = null;
    }

    private static void tickAutoMine(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult targetHit)
                || targetHit.getType() != HitResult.Type.BLOCK) {
            stopBlockBreaking(client);
            return;
        }

        BlockPos targetPosition = targetHit.getBlockPos();
        BlockState targetState = client.world.getBlockState(targetPosition);

        if (!isBreakable(client, targetPosition, targetState)) {
            stopBlockBreaking(client);
            return;
        }

        double maximumRange = ModuleManager
                .getNumberSetting("auto_mine", "range")
                .map(NumberSetting::getValue)
                .orElse(DEFAULT_INTERACTION_RANGE);

        if (!isWithinReach(client.player, targetPosition, maximumRange)) {
            stopBlockBreaking(client);
            return;
        }

        boolean requireAttackKey = ModuleManager
                .getBooleanSetting("auto_mine", "require_attack")
                .map(BooleanSetting::getValue)
                .orElse(false);

        if (requireAttackKey && !client.options.attackKey.isPressed()) {
            stopBlockBreaking(client);
            return;
        }

        advanceBlockBreaking(client, targetPosition, targetHit.getSide(), "auto_mine");
    }

    private static void tickNuker(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult centerHit)
                || centerHit.getType() != HitResult.Type.BLOCK) {
            stopBlockBreaking(client);
            return;
        }

        boolean requireAttackKey = ModuleManager
                .getBooleanSetting("nuker", "require_attack")
                .map(BooleanSetting::getValue)
                .orElse(true);

        if (requireAttackKey && !client.options.attackKey.isPressed()) {
            stopBlockBreaking(client);
            return;
        }

        BlockPos centerPosition = centerHit.getBlockPos();
        BlockState centerState = client.world.getBlockState(centerPosition);

        if (!isBreakable(client, centerPosition, centerState)) {
            stopBlockBreaking(client);
            return;
        }

        int radius = ModuleManager
                .getNumberSetting("nuker", "radius")
                .map(NumberSetting::getIntValue)
                .orElse(1);

        BlockPos selectedPosition = findNearestMatchingBlock(
                client,
                centerPosition,
                centerState.getBlock(),
                radius
        );

        if (selectedPosition == null) {
            stopBlockBreaking(client);
            return;
        }

        BlockHitResult visibleHit = raycastToBlock(client, selectedPosition);

        if (visibleHit == null) {
            stopBlockBreaking(client);
            return;
        }

        advanceBlockBreaking(
                client,
                selectedPosition,
                visibleHit.getSide(),
                "nuker"
        );
    }

    private static BlockPos findNearestMatchingBlock(
            MinecraftClient client,
            BlockPos center,
            Block targetBlock,
            int radius
    ) {
        ClientPlayerEntity player = client.player;
        BlockPos bestPosition = null;
        double bestDistance = Double.MAX_VALUE;

        for (int offsetX = -radius; offsetX <= radius; offsetX++) {
            for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                    double areaDistance = offsetX * offsetX
                            + offsetY * offsetY
                            + offsetZ * offsetZ;

                    if (areaDistance > (double) radius * radius) {
                        continue;
                    }

                    BlockPos candidate = center.add(offsetX, offsetY, offsetZ);
                    BlockState candidateState = client.world.getBlockState(candidate);

                    if (candidateState.getBlock() != targetBlock
                            || !isBreakable(client, candidate, candidateState)) {
                        continue;
                    }

                    double playerDistance = player.getEyePos()
                            .squaredDistanceTo(Vec3d.ofCenter(candidate));

                    if (playerDistance > 36.0D || playerDistance >= bestDistance) {
                        continue;
                    }

                    if (raycastToBlock(client, candidate) == null) {
                        continue;
                    }

                    bestPosition = candidate.toImmutable();
                    bestDistance = playerDistance;
                }
            }
        }

        return bestPosition;
    }

    private static void tickAutoFarm(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (pendingReplant != null) {
            if (tryReplant(client)) {
                return;
            }
        }

        if (currentFarmTarget != null) {
            BlockState currentState = client.world.getBlockState(currentFarmTarget);

            if (currentState.isAir()) {
                if (currentFarmSeed != null
                        && ModuleManager.getBooleanSetting("auto_farm", "replant")
                        .map(BooleanSetting::getValue)
                        .orElse(true)) {
                    pendingReplant = new PendingReplant(
                            currentFarmTarget.toImmutable(),
                            currentFarmSeed
                    );
                    replantAttempts = 0;
                }

                currentFarmTarget = null;
                currentFarmSeed = null;
                stopBlockBreaking(client);

                if (pendingReplant != null) {
                    tryReplant(client);
                }

                return;
            }

            if (!(currentState.getBlock() instanceof CropBlock cropBlock)
                    || !cropBlock.isMature(currentState)) {
                currentFarmTarget = null;
                currentFarmSeed = null;
                stopBlockBreaking(client);
            } else {
                BlockHitResult visibleHit = raycastToBlock(client, currentFarmTarget);

                if (visibleHit == null) {
                    stopBlockBreaking(client);
                    return;
                }

                advanceBlockBreaking(
                        client,
                        currentFarmTarget,
                        visibleHit.getSide(),
                        "auto_farm"
                );

                return;
            }
        }

        int scanRange = ModuleManager
                .getNumberSetting("auto_farm", "scan_range")
                .map(NumberSetting::getIntValue)
                .orElse(5);

        BlockPos targetCrop = findNearestMatureCrop(client, scanRange);

        if (targetCrop == null) {
            stopBlockBreaking(client);
            return;
        }

        BlockState targetState = client.world.getBlockState(targetCrop);
        Item replantItem = getReplantItem(targetState);

        if (!isBreakable(client, targetCrop, targetState)) {
            return;
        }

        currentFarmTarget = targetCrop.toImmutable();
        currentFarmSeed = replantItem;

        BlockHitResult targetHit = raycastToBlock(client, targetCrop);

        if (targetHit == null) {
            currentFarmTarget = null;
            currentFarmSeed = null;
            stopBlockBreaking(client);
            return;
        }

        advanceBlockBreaking(
                client,
                targetCrop,
                targetHit.getSide(),
                "auto_farm"
        );
    }

    private static BlockPos findNearestMatureCrop(
            MinecraftClient client,
            int scanRange
    ) {
        ClientPlayerEntity player = client.player;
        BlockPos center = player.getBlockPos();

        BlockPos nearestCrop = null;
        double nearestDistance = Double.MAX_VALUE;

        for (int offsetX = -scanRange; offsetX <= scanRange; offsetX++) {
            for (int offsetY = -2; offsetY <= 2; offsetY++) {
                for (int offsetZ = -scanRange; offsetZ <= scanRange; offsetZ++) {
                    BlockPos candidate = center.add(offsetX, offsetY, offsetZ);
                    BlockState state = client.world.getBlockState(candidate);

                    if (!(state.getBlock() instanceof CropBlock cropBlock)
                            || !cropBlock.isMature(state)) {
                        continue;
                    }

                    if (getReplantItem(state) == null) {
                        continue;
                    }

                    double distance = player.getEyePos()
                            .squaredDistanceTo(Vec3d.ofCenter(candidate));

                    if (distance > 36.0D || distance >= nearestDistance) {
                        continue;
                    }

                    if (raycastToBlock(client, candidate) == null) {
                        continue;
                    }

                    nearestCrop = candidate.toImmutable();
                    nearestDistance = distance;
                }
            }
        }

        return nearestCrop;
    }

    private static boolean tryReplant(MinecraftClient client) {
        if (pendingReplant == null) {
            return false;
        }

        if (replantRetryTicks > 0) {
            replantRetryTicks--;
            return true;
        }

        BlockPos cropPosition = pendingReplant.cropPosition();
        BlockPos farmlandPosition = cropPosition.down();

        BlockState cropSpace = client.world.getBlockState(cropPosition);
        BlockState farmlandState = client.world.getBlockState(farmlandPosition);

        if (!cropSpace.isAir()) {
            // Another crop or block already occupies the space; do not stall the farm.
            pendingReplant = null;
            replantAttempts = 0;
            return false;
        }

        if (!farmlandState.isOf(Blocks.FARMLAND)) {
            pendingReplant = null;
            return false;
        }

        int seedSlot = findHotbarItem(client.player, pendingReplant.seedItem());

        if (seedSlot < 0) {
            pendingReplant = null;
            replantAttempts = 0;
            return false;
        }

        int previousSelectedSlot = client.player.getInventory().selectedSlot;

        try {
            client.player.getInventory().selectedSlot = seedSlot;

            Vec3d hitPosition = new Vec3d(
                    farmlandPosition.getX() + 0.5D,
                    farmlandPosition.getY() + 1.0D,
                    farmlandPosition.getZ() + 0.5D
            );

            BlockHitResult placementHit = new BlockHitResult(
                    hitPosition,
                    Direction.UP,
                    farmlandPosition,
                    false
            );

            ActionResult result = client.interactionManager.interactBlock(
                    client.player,
                    Hand.MAIN_HAND,
                    placementHit
            );

            if (result.isAccepted()) {
                pendingReplant = null;
                replantAttempts = 0;
            } else {
                replantAttempts++;
                if (replantAttempts >= 3) {
                    pendingReplant = null;
                    replantAttempts = 0;
                    return false;
                }
                replantRetryTicks = REPLANT_RETRY_INTERVAL;
            }
        } finally {
            client.player.getInventory().selectedSlot = previousSelectedSlot;
        }

        return true;
    }

    private static int findHotbarItem(
            ClientPlayerEntity player,
            Item requiredItem
    ) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getStack(slot).isOf(requiredItem)) {
                return slot;
            }
        }

        return -1;
    }

    private static Item getReplantItem(BlockState cropState) {
        if (cropState.isOf(Blocks.WHEAT)) {
            return Items.WHEAT_SEEDS;
        }

        if (cropState.isOf(Blocks.CARROTS)) {
            return Items.CARROT;
        }

        if (cropState.isOf(Blocks.POTATOES)) {
            return Items.POTATO;
        }

        if (cropState.isOf(Blocks.BEETROOTS)) {
            return Items.BEETROOT_SEEDS;
        }

        return null;
    }

    private static void advanceBlockBreaking(
            MinecraftClient client,
            BlockPos position,
            Direction side,
            String moduleId
    ) {
        if (currentBreakingPosition == null
                || !currentBreakingPosition.equals(position)
                || !Objects.equals(currentBreakingModule, moduleId)) {
            stopBlockBreaking(client);

            boolean started = client.interactionManager.attackBlock(position, side);

            if (!started) {
                return;
            }

            currentBreakingPosition = position.toImmutable();
            currentBreakingModule = moduleId;
        }

        client.interactionManager.updateBlockBreakingProgress(position, side);

        if (client.world.getBlockState(position).isAir()) {
            stopBlockBreaking(client);
        }
    }

    private static boolean isBreakable(
            MinecraftClient client,
            BlockPos position,
            BlockState state
    ) {
        if (state.isAir()) {
            return false;
        }

        float hardness = state.getHardness(client.world, position);

        return hardness >= 0.0F;
    }

    private static boolean isWithinReach(
            ClientPlayerEntity player,
            BlockPos position,
            double maximumRange
    ) {
        return player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(position))
                <= maximumRange * maximumRange;
    }

    private static BlockHitResult raycastToBlock(
            MinecraftClient client,
            BlockPos position
    ) {
        Vec3d start = client.player.getEyePos();
        Vec3d end = Vec3d.ofCenter(position);

        BlockHitResult result = client.world.raycast(new RaycastContext(
                start,
                end,
                RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE,
                client.player
        ));

        if (result.getType() != HitResult.Type.BLOCK
                || !result.getBlockPos().equals(position)) {
            return null;
        }

        return result;
    }

    private static void stopBreakingWhenModuleChanges(
            MinecraftClient client,
            String expectedModule
    ) {
        if (currentBreakingModule != null
                && !currentBreakingModule.equals(expectedModule)) {
            stopBlockBreaking(client);
        }
    }

    private static void stopBlockBreaking(MinecraftClient client) {
        if (currentBreakingPosition != null && client.interactionManager != null) {
            client.interactionManager.cancelBlockBreaking();
        }

        currentBreakingPosition = null;
        currentBreakingModule = null;
    }

    private static void clearRuntimeState(MinecraftClient client) {
        stopBlockBreaking(client);

        currentFarmTarget = null;
        currentFarmSeed = null;
        pendingReplant = null;
        replantRetryTicks = 0;
        replantAttempts = 0;
    }

    private record PendingReplant(
            BlockPos cropPosition,
            Item seedItem
    ) {
    }
}
