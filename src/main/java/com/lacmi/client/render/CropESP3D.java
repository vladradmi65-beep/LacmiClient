package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Maintains a small cache of mature crop positions for the 3D renderer.
 *
 * The world is scanned on client ticks rather than on every rendered frame.
 * This keeps the cost predictable on lower-powered systems and prevents the
 * rendering callback from doing a full block search every frame.
 */
public final class CropESP3D {
    private static final int REFRESH_INTERVAL_TICKS = 8;
    private static final int MAX_CACHED_CROPS = 256;

    private static List<BlockPos> visibleCrops = List.of();

    private static ClientWorld cachedWorld;
    private static BlockPos cachedCenter;
    private static int cachedRange = -1;
    private static int ticksSinceRefresh;

    private CropESP3D() {
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            clearCache();
            return;
        }

        if (!ModuleManager.isEnabled("crop_esp_3d")) {
            clearCache();
            return;
        }

        int scanRange = ModuleManager
                .getNumberSetting("crop_esp_3d", "range")
                .map(NumberSetting::getIntValue)
                .orElse(6);

        BlockPos currentCenter = client.player.getBlockPos();

        boolean worldChanged = cachedWorld != client.world;
        boolean positionChanged = cachedCenter == null || !cachedCenter.equals(currentCenter);
        boolean rangeChanged = cachedRange != scanRange;
        boolean refreshIntervalElapsed = ticksSinceRefresh >= REFRESH_INTERVAL_TICKS;

        if (!worldChanged
                && !positionChanged
                && !rangeChanged
                && !refreshIntervalElapsed) {
            ticksSinceRefresh++;
            return;
        }

        refreshCache(client.world, currentCenter, scanRange);
    }

    private static void refreshCache(
            ClientWorld world,
            BlockPos center,
            int scanRange
    ) {
        List<BlockPos> discoveredCrops = new ArrayList<>();

        search:
        for (int offsetX = -scanRange; offsetX <= scanRange; offsetX++) {
            for (int offsetY = -2; offsetY <= 2; offsetY++) {
                for (int offsetZ = -scanRange; offsetZ <= scanRange; offsetZ++) {
                    BlockPos position = center.add(offsetX, offsetY, offsetZ);
                    BlockState state = world.getBlockState(position);

                    if (state.getBlock() instanceof CropBlock cropBlock
                            && cropBlock.isMature(state)) {
                        discoveredCrops.add(position.toImmutable());

                        if (discoveredCrops.size() >= MAX_CACHED_CROPS) {
                            break search;
                        }
                    }
                }
            }
        }

        visibleCrops = List.copyOf(discoveredCrops);
        cachedWorld = world;
        cachedCenter = center.toImmutable();
        cachedRange = scanRange;
        ticksSinceRefresh = 0;
    }

    public static List<BlockPos> getVisibleCrops() {
        return visibleCrops;
    }

    private static void clearCache() {
        visibleCrops = List.of();
        cachedWorld = null;
        cachedCenter = null;
        cachedRange = -1;
        ticksSinceRefresh = 0;
    }
}
