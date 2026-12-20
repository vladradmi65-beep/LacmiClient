package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Shared world-space renderer for LacmiClient.
 *
 * This is a dedicated 3D path. It runs from Fabric's AFTER_ENTITIES world
 * render event and uses the current world matrices and vertex consumers.
 *
 * RenderLayer.getLines() keeps the standard world depth test enabled, so
 * mature crop outlines are occluded by terrain instead of showing through
 * walls.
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

    private static void renderWorld(WorldRenderContext context) {
        if (!ModuleManager.isEnabled("crop_esp_3d")) {
            return;
        }

        if (context.world() == null || context.camera() == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();

        if (matrices == null || consumers == null) {
            return;
        }

        if (CropESP3D.getVisibleCrops().isEmpty()) {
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
            for (BlockPos position : CropESP3D.getVisibleCrops()) {
                drawMatureCropOutline(
                        context,
                        matrices,
                        lineConsumer,
                        position
                );
            }
        } finally {
            matrices.pop();
        }
    }

    private static void drawMatureCropOutline(
            WorldRenderContext context,
            MatrixStack matrices,
            VertexConsumer lineConsumer,
            BlockPos position
    ) {
        BlockState state = context.world().getBlockState(position);

        if (!(state.getBlock() instanceof CropBlock cropBlock)) {
            return;
        }

        if (!cropBlock.isMature(state)) {
            return;
        }

        Box localBounds = state
                .getOutlineShape(context.world(), position)
                .getBoundingBox();

        if (localBounds.getLengthX() <= 0.0D
                || localBounds.getLengthY() <= 0.0D
                || localBounds.getLengthZ() <= 0.0D) {
            return;
        }

        double minX = position.getX() + localBounds.minX;
        double minY = position.getY() + localBounds.minY;
        double minZ = position.getZ() + localBounds.minZ;

        double maxX = position.getX() + localBounds.maxX;
        double maxY = position.getY() + localBounds.maxY;
        double maxZ = position.getZ() + localBounds.maxZ;

        VertexRendering.drawBox(
                matrices,
                lineConsumer,
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                0.42F,
                0.92F,
                0.62F,
                0.95F
        );
    }
}
