package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.ModeSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.NumberSetting;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import com.lacmi.client.render.RegionMarkerController.RegionMarker;
import com.lacmi.client.render.OreESPScanner;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Shared world-space renderer for LacmiClient.
 *
 * Stage 5 uses Minecraft's normal world-render callback. Stage 6 will add
 * independent effects drawn through LacmiRender2D.
 *
 * The line layer keeps the normal depth test enabled, so crop and dropped
 * item outlines are occluded by solid terrain.
 */
public final class LacmiRender3D {
    private static boolean initialized;

    private LacmiRender3D() {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }

        initialized = true;
        WorldRenderEvents.AFTER_ENTITIES.register(LacmiRender3D::renderWorld);
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static void renderWorld(WorldRenderContext context) {
        boolean renderCrops = ModuleManager.isEnabled("crop_esp_3d");
        boolean renderItems = ModuleManager.isEnabled("item_esp_3d");
        boolean renderHat = ModuleManager.isEnabled("new_year_hat");
        boolean renderOres = ModuleManager.isEnabled("ore_esp");
        boolean renderMarkers = ModuleManager.isEnabled("region_marker");

        if ((!renderCrops && !renderItems && !renderHat && !renderOres && !renderMarkers)
                || context.world() == null
                || context.camera() == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();

        if (matrices == null || consumers == null) {
            return;
        }

        Vec3d cameraPosition = context.camera().getPos();
        VertexConsumer lineConsumer = consumers.getBuffer(RenderLayer.getLines());

        matrices.push();
        matrices.translate(
                -cameraPosition.x,
                -cameraPosition.y,
                -cameraPosition.z
        );

        try {
            if (renderCrops) {
                renderMatureCrops(context, matrices, lineConsumer);
            }

            if (renderItems) {
                renderDroppedItems(
                        context,
                        matrices,
                        lineConsumer,
                        cameraPosition
                );
            }

            if (renderHat) {
                renderNewYearHats(context, matrices, lineConsumer);
            }

            if (renderOres) {
                renderOres(matrices, lineConsumer);
            }

            if (renderMarkers) {
                renderRegionMarkers(context, matrices, lineConsumer);
            }
        } finally {
            matrices.pop();
        }
    }

    private static void renderNewYearHats(
            WorldRenderContext context,
            MatrixStack matrices,
            VertexConsumer lineConsumer
    ) {
        String targets = ModuleManager
                .getModeSetting("new_year_hat", "targets")
                .map(ModeSetting::getValue)
                .orElse("SELF");

        boolean snowflakes = ModuleManager
                .getBooleanSetting("new_year_hat", "snowflakes")
                .map(setting -> setting.getValue())
                .orElse(true);

        PlayerEntity self = MinecraftClient.getInstance().player;

        for (PlayerEntity player : context.world().getPlayers()) {
            if (!"ALL".equals(targets) && player != self) {
                continue;
            }

            Box body = player.getBoundingBox();
            double centerX = (body.minX + body.maxX) * 0.5D;
            double centerZ = (body.minZ + body.maxZ) * 0.5D;
            double baseY = body.maxY + 0.025D;

            // White fur brim.
            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(centerX - 0.225D, baseY, centerZ - 0.225D,
                            centerX + 0.225D, baseY + 0.085D, centerZ + 0.225D),
                    0.96F, 0.97F, 1.0F, 1.0F
            );

            // Three red tiers lean slightly to one side to create a curved Santa-cap silhouette.
            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(centerX - 0.17D, baseY + 0.08D, centerZ - 0.17D,
                            centerX + 0.19D, baseY + 0.25D, centerZ + 0.19D),
                    0.95F, 0.16F, 0.20F, 1.0F
            );
            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(centerX - 0.105D + 0.025D, baseY + 0.23D, centerZ - 0.105D,
                            centerX + 0.135D + 0.025D, baseY + 0.39D, centerZ + 0.135D),
                    0.95F, 0.16F, 0.20F, 1.0F
            );
            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(centerX - 0.055D + 0.05D, baseY + 0.37D, centerZ - 0.055D,
                            centerX + 0.075D + 0.05D, baseY + 0.50D, centerZ + 0.075D),
                    0.95F, 0.16F, 0.20F, 1.0F
            );

            // Pom-pom.
            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(centerX + 0.02D, baseY + 0.48D, centerZ - 0.045D,
                            centerX + 0.13D, baseY + 0.59D, centerZ + 0.065D),
                    0.98F, 0.99F, 1.0F, 1.0F
            );

            if (snowflakes) {
                VertexRendering.drawBox(
                        matrices, lineConsumer,
                        new Box(centerX - 0.31D, baseY + 0.17D, centerZ - 0.04D,
                                centerX - 0.27D, baseY + 0.21D, centerZ + 0.00D),
                        0.88F, 0.95F, 1.0F, 0.85F
                );
                VertexRendering.drawBox(
                        matrices, lineConsumer,
                        new Box(centerX + 0.25D, baseY + 0.32D, centerZ + 0.08D,
                                centerX + 0.29D, baseY + 0.36D, centerZ + 0.12D),
                        0.88F, 0.95F, 1.0F, 0.85F
                );
            }
        }
    }

    private static void renderOres(
            MatrixStack matrices,
            VertexConsumer lineConsumer
    ) {
        for (OreESPScanner.OreMarker ore : OreESPScanner.getVisibleOres()) {
            BlockPos position = ore.position();
            int color = ore.color();

            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(
                            position.getX() - 0.015D,
                            position.getY() - 0.015D,
                            position.getZ() - 0.015D,
                            position.getX() + 1.015D,
                            position.getY() + 1.015D,
                            position.getZ() + 1.015D
                    ),
                    ((color >>> 16) & 0xFF) / 255.0F,
                    ((color >>> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F,
                    0.95F
            );
        }
    }

    private static void renderRegionMarkers(
            WorldRenderContext context,
            MatrixStack matrices,
            VertexConsumer lineConsumer
    ) {
        String dimension = context.world().getRegistryKey().getValue().toString();

        for (RegionMarker marker : RegionMarkerController.getMarkers(dimension)) {
            BlockPos position = marker.position();
            int color = marker.color();

            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    new Box(
                            position.getX() - 0.045D,
                            position.getY() - 0.045D,
                            position.getZ() - 0.045D,
                            position.getX() + 1.045D,
                            position.getY() + 1.045D,
                            position.getZ() + 1.045D
                    ),
                    ((color >>> 16) & 0xFF) / 255.0F,
                    ((color >>> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F,
                    1.0F
            );
        }
    }

    private static void renderMatureCrops(
            WorldRenderContext context,
            MatrixStack matrices,
            VertexConsumer lineConsumer
    ) {
        for (BlockPos position : CropESP3D.getVisibleCrops()) {
            BlockState state = context.world().getBlockState(position);

            if (!(state.getBlock() instanceof CropBlock cropBlock)
                    || !cropBlock.isMature(state)) {
                continue;
            }

            Box localBounds = state
                    .getOutlineShape(context.world(), position)
                    .getBoundingBox();

            if (localBounds.getLengthX() <= 0.0D
                    || localBounds.getLengthY() <= 0.0D
                    || localBounds.getLengthZ() <= 0.0D) {
                continue;
            }

            Box worldBounds = localBounds.offset(
                    position.getX(),
                    position.getY(),
                    position.getZ()
            );

            VertexRendering.drawBox(
                    matrices,
                    lineConsumer,
                    worldBounds,
                    0.42F,
                    0.92F,
                    0.62F,
                    0.95F
            );
        }
    }

    private static void renderDroppedItems(
            WorldRenderContext context,
            MatrixStack matrices,
            VertexConsumer lineConsumer,
            Vec3d cameraPosition
    ) {
        double range = ModuleManager
                .getNumberSetting("item_esp_3d", "range")
                .map(NumberSetting::getValue)
                .orElse(24.0D);

        boolean includeExperienceOrbs = ModuleManager
                .getBooleanSetting("item_esp_3d", "include_xp")
                .map(BooleanSetting::getValue)
                .orElse(true);

        double rangeSquared = range * range;

        for (Entity entity : context.world().getEntities()) {
            if (entity == context.camera().getFocusedEntity()
                    || entity.squaredDistanceTo(cameraPosition) > rangeSquared) {
                continue;
            }

            if (entity instanceof ItemEntity itemEntity) {
                if (itemEntity.getStack().isEmpty()) {
                    continue;
                }

                VertexRendering.drawBox(
                        matrices,
                        lineConsumer,
                        itemEntity.getBoundingBox().expand(0.06D),
                        0.36F,
                        0.78F,
                        1.0F,
                        0.92F
                );

                continue;
            }

            if (includeExperienceOrbs && entity instanceof ExperienceOrbEntity) {
                VertexRendering.drawBox(
                        matrices,
                        lineConsumer,
                        entity.getBoundingBox().expand(0.08D),
                        0.35F,
                        1.0F,
                        0.52F,
                        0.92F
                );
            }
        }
    }
}
