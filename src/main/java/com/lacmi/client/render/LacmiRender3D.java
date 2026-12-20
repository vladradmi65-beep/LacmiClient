package com.lacmi.client.render;

import com.lacmi.client.core.ModuleManager;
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

        if ((!renderCrops && !renderItems)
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
        } finally {
            matrices.pop();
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
