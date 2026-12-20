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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Shared Minecraft world renderer used by LacmiClient Render modules.
 *
 * This is the vanilla world-render pass (stage 5). The following project
 * stage will add additional visuals to the separate Lacmi 2D drawing layer.
 *
 * The line layer keeps the normal depth test enabled. Entity boxes and crop
 * outlines are occluded by solid terrain rather than being forced through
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
        boolean renderCrops = ModuleManager.isEnabled("crop_esp_3d");
        boolean renderEntities = ModuleManager.isEnabled("entity_esp_3d");

        if ((!renderCrops && !renderEntities)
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

            if (renderEntities) {
                renderLivingEntityBoxes(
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

    private static void renderLivingEntityBoxes(
            WorldRenderContext context,
            MatrixStack matrices,
            VertexConsumer lineConsumer,
            Vec3d cameraPosition
    ) {
        double range = ModuleManager
                .getNumberSetting("entity_esp_3d", "range")
                .map(NumberSetting::getValue)
                .orElse(32.0D);

        boolean playersOnly = ModuleManager
                .getBooleanSetting("entity_esp_3d", "players_only")
                .map(BooleanSetting::getValue)
                .orElse(true);

        double rangeSquared = range * range;

        for (Entity entity : context.world().getEntities()) {
            if (!(entity instanceof LivingEntity livingEntity)
                    || !livingEntity.isAlive()
                    || livingEntity.isRemoved()
                    || entity == context.camera().getFocusedEntity()) {
                continue;
            }

            if (playersOnly && !(entity instanceof PlayerEntity)) {
                continue;
            }

            if (entity.squaredDistanceTo(cameraPosition) > rangeSquared) {
                continue;
            }

            Box bounds = entity.getBoundingBox().expand(0.035D);

            if (entity instanceof PlayerEntity) {
                VertexRendering.drawBox(
                        matrices,
                        lineConsumer,
                        bounds,
                        0.98F,
                        0.32F,
                        0.38F,
                        0.96F
                );
            } else {
                VertexRendering.drawBox(
                        matrices,
                        lineConsumer,
                        bounds,
                        0.35F,
                        0.72F,
                        1.0F,
                        0.92F
                );
            }
        }
    }
}
