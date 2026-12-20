package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Client-side RG marker helper.
 *
 * When the player places a diamond, iron, gold or netherite block, the helper
 * confirms that the block actually appeared and stores a local marker at that
 * position. It never sends region-management commands and cannot create a
 * server-side protection region on its own.
 */
public final class RegionMarkerController {
    private static final Map<String, RegionMarker> MARKERS = new LinkedHashMap<>();
    private static final List<PendingMarker> PENDING = new ArrayList<>();
    private static Path configFile;
    private static boolean initialized;

    private RegionMarkerController() {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        load();

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient() || !ModuleManager.isEnabled("region_marker")) {
                return ActionResult.PASS;
            }

            ItemStack stack = player.getStackInHand(hand);
            Block expectedBlock = getMarkerBlock(stack);
            if (expectedBlock == null) {
                return ActionResult.PASS;
            }

            BlockPos placePosition = hitResult.getBlockPos()
                    .offset(hitResult.getSide())
                    .toImmutable();

            synchronized (PENDING) {
                PENDING.add(new PendingMarker(placePosition, expectedBlock, getMaterialName(expectedBlock)));
            }
            return ActionResult.PASS;
        });
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null) {
            synchronized (PENDING) {
                PENDING.clear();
            }
            return;
        }

        synchronized (PENDING) {
            Iterator<PendingMarker> iterator = PENDING.iterator();
            while (iterator.hasNext()) {
                PendingMarker pending = iterator.next();

                if (client.world.getBlockState(pending.position()).isOf(pending.block())) {
                    addMarker(client, pending.position(), pending.material());
                    iterator.remove();
                } else if (++pending.age > 8) {
                    iterator.remove();
                }
            }
        }
    }

    private static Block getMarkerBlock(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        if (stack.isOf(Items.DIAMOND_BLOCK)) return Blocks.DIAMOND_BLOCK;
        if (stack.isOf(Items.IRON_BLOCK)) return Blocks.IRON_BLOCK;
        if (stack.isOf(Items.GOLD_BLOCK)) return Blocks.GOLD_BLOCK;
        if (stack.isOf(Items.NETHERITE_BLOCK)) return Blocks.NETHERITE_BLOCK;
        return null;
    }

    private static String getMaterialName(Block block) {
        if (block == Blocks.DIAMOND_BLOCK) return "Diamond";
        if (block == Blocks.IRON_BLOCK) return "Iron";
        if (block == Blocks.GOLD_BLOCK) return "Gold";
        return "Netherite";
    }

    private static int getMaterialColor(String material) {
        return switch (material) {
            case "Diamond" -> 0xFF55D8E8;
            case "Iron" -> 0xFFC9D3DD;
            case "Gold" -> 0xFFFFD45A;
            default -> 0xFFB58BEA;
        };
    }

    private static void addMarker(MinecraftClient client, BlockPos position, String material) {
        if (client.world == null) {
            return;
        }

        String dimension = client.world.getRegistryKey().getValue().toString();
        String key = dimension + "|" + position.getX() + "|" + position.getY() + "|" + position.getZ();

        synchronized (MARKERS) {
            if (MARKERS.containsKey(key)) {
                return;
            }

            MARKERS.put(key, new RegionMarker(
                    position.toImmutable(),
                    dimension,
                    material,
                    getMaterialColor(material)
            ));

            while (MARKERS.size() > 200) {
                String firstKey = MARKERS.keySet().iterator().next();
                MARKERS.remove(firstKey);
            }
        }

        save();

        if (client.inGameHud != null) {
            client.inGameHud.setOverlayMessage(
                    Text.literal("Lacmi RG marker saved: " + material + " @ "
                            + position.getX() + " " + position.getY() + " " + position.getZ()),
                    false
            );
        }
    }

    public static List<RegionMarker> getMarkers() {
        synchronized (MARKERS) {
            return List.copyOf(MARKERS.values());
        }
    }

    public static List<RegionMarker> getMarkers(String dimension) {
        synchronized (MARKERS) {
            return MARKERS.values().stream()
                    .filter(marker -> marker.dimension().equals(dimension))
                    .toList();
        }
    }

    public static int clearDimension(String dimension) {
        int before;
        synchronized (MARKERS) {
            before = MARKERS.size();
            MARKERS.entrySet().removeIf(entry -> entry.getValue().dimension().equals(dimension));
        }
        int removed = before - getMarkers().size();
        if (removed > 0) {
            save();
        }
        return removed;
    }

    public static int clearAll() {
        int removed;
        synchronized (MARKERS) {
            removed = MARKERS.size();
            MARKERS.clear();
        }
        if (removed > 0) {
            save();
        }
        return removed;
    }

    private static void load() {
        configFile = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config")
                .resolve("lacmi-region-markers.properties");

        Properties properties = new Properties();
        try {
            Files.createDirectories(configFile.getParent());
            if (Files.exists(configFile)) {
                try (InputStream input = Files.newInputStream(configFile)) {
                    properties.load(input);
                }
            }

            synchronized (MARKERS) {
                MARKERS.clear();
                for (String key : properties.stringPropertyNames()) {
                    if (!key.startsWith("marker.")) {
                        continue;
                    }

                    String[] parts = properties.getProperty(key, "").split("\\|", -1);
                    if (parts.length != 5) {
                        continue;
                    }

                    try {
                        String dimension = parts[0];
                        BlockPos position = new BlockPos(
                                Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]),
                                Integer.parseInt(parts[3])
                        );
                        String material = parts[4];

                        if (!List.of("Diamond", "Iron", "Gold", "Netherite").contains(material)) {
                            continue;
                        }

                        String markerKey = dimension + "|" + position.getX()
                                + "|" + position.getY() + "|" + position.getZ();
                        MARKERS.put(markerKey, new RegionMarker(
                                position,
                                dimension,
                                material,
                                getMaterialColor(material)
                        ));
                    } catch (NumberFormatException ignored) {
                        // Ignore malformed entries and keep valid markers.
                    }
                }
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not load RG markers: " + exception.getMessage());
        }
    }

    private static void save() {
        if (configFile == null) {
            return;
        }

        Properties properties = new Properties();
        synchronized (MARKERS) {
            int index = 0;
            for (RegionMarker marker : MARKERS.values()) {
                String value = marker.dimension() + "|"
                        + marker.position().getX() + "|"
                        + marker.position().getY() + "|"
                        + marker.position().getZ() + "|"
                        + marker.material();
                properties.setProperty("marker." + index++, value);
            }
        }

        Path temporary = configFile.resolveSibling(configFile.getFileName() + ".tmp");
        try {
            Files.createDirectories(configFile.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "LacmiClient local RG marker positions");
            }

            try {
                Files.move(
                        temporary,
                        configFile,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE
                );
            } catch (IOException ignored) {
                Files.move(
                        temporary,
                        configFile,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
            }
        } catch (IOException exception) {
            System.err.println("[LacmiClient] Could not save RG markers: " + exception.getMessage());
        }
    }

    public record RegionMarker(BlockPos position, String dimension, String material, int color) {
    }

    private static final class PendingMarker {
        private final BlockPos position;
        private final Block block;
        private final String material;
        private int age;

        private PendingMarker(BlockPos position, Block block, String material) {
            this.position = position;
            this.block = block;
            this.material = material;
        }

        private BlockPos position() {
            return position;
        }

        private Block block() {
            return block;
        }

        private String material() {
            return material;
        }
    }
}
