package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Cached, bounded scan of loaded chunks for common overworld ores. */
public final class OreESPScanner {
    private static final int MAX_RESULTS = 350;
    private static List<OreMarker> visibleOres = List.of();
    private static BlockPos lastCenter;
    private static Object lastWorld;
    private static int ticksSinceScan;

    private OreESPScanner() {
    }

    public static void tick(MinecraftClient client) {
        if (!ModuleManager.isEnabled("ore_esp")
                || client.player == null
                || client.world == null) {
            visibleOres = List.of();
            lastCenter = null;
            lastWorld = null;
            ticksSinceScan = 0;
            return;
        }

        BlockPos center = client.player.getBlockPos();
        if (lastWorld == client.world
                && lastCenter != null
                && center.getSquaredDistance(lastCenter) < 9.0D
                && ++ticksSinceScan < 12) {
            return;
        }

        ticksSinceScan = 0;
        lastWorld = client.world;
        lastCenter = center.toImmutable();

        int range = ModuleManager
                .getNumberSetting("ore_esp", "range")
                .map(NumberSetting::getIntValue)
                .orElse(12);

        List<OreMarker> found = new ArrayList<>();
        int minY = Math.max(client.world.getBottomY(), center.getY() - 10);
        int maxY = Math.min(client.world.getBottomY() + client.world.getHeight() - 1, center.getY() + 10);

        for (int x = center.getX() - range; x <= center.getX() + range; x++) {
            for (int z = center.getZ() - range; z <= center.getZ() + range; z++) {
                if (!client.world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                for (int y = minY; y <= maxY; y++) {
                    BlockPos position = new BlockPos(x, y, z);
                    int color = colorFor(client.world.getBlockState(position).getBlock());
                    if (color == 0) {
                        continue;
                    }

                    found.add(new OreMarker(position.toImmutable(), color));
                    if (found.size() >= MAX_RESULTS) {
                        visibleOres = List.copyOf(found);
                        return;
                    }
                }
            }
        }

        visibleOres = List.copyOf(found);
    }

    private static int colorFor(Block block) {
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) return 0xFF55E5F2;
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) return 0xFF55E58A;
        if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE
                || block == Blocks.NETHER_GOLD_ORE) return 0xFFFFD45A;
        if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) return 0xFFC9D3DD;
        if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) return 0xFFDA8A55;
        if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) return 0xFF668BFF;
        if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) return 0xFFFF6262;
        if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) return 0xFF9099A8;
        if (block == Blocks.NETHER_QUARTZ_ORE) return 0xFFF1E5D4;
        return 0;
    }

    public static List<OreMarker> getVisibleOres() {
        return visibleOres;
    }

    public record OreMarker(BlockPos position, int color) {
    }
}
