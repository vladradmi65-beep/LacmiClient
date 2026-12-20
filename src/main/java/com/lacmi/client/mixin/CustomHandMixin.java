package com.lacmi.client.mixin;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the CustomHand transform around the normal first-person item render.
 *
 * A balanced push/pop pair is used for every render call, including when the
 * module is disabled, so the shared matrix stack is never left transformed.
 */
@Mixin(HeldItemRenderer.class)
public abstract class CustomHandMixin {
    @Inject(
            method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("HEAD")
    )
    private void lacmi$beginCustomHandTransform(
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider.Immediate vertexConsumers,
            ClientPlayerEntity player,
            int light,
            CallbackInfo callbackInfo
    ) {
        matrices.push();

        if (!ModuleManager.isEnabled("custom_hand")) {
            return;
        }

        double scale = ModuleManager
                .getNumberSetting("custom_hand", "scale")
                .map(NumberSetting::getValue)
                .orElse(1.0D);

        double horizontalOffset = ModuleManager
                .getNumberSetting("custom_hand", "horizontal_offset")
                .map(NumberSetting::getValue)
                .orElse(0.0D);

        matrices.translate(horizontalOffset, 0.0D, 0.0D);
        matrices.scale((float) scale, (float) scale, (float) scale);
    }

    @Inject(
            method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("TAIL")
    )
    private void lacmi$endCustomHandTransform(
            float tickDelta,
            MatrixStack matrices,
            VertexConsumerProvider.Immediate vertexConsumers,
            ClientPlayerEntity player,
            int light,
            CallbackInfo callbackInfo
    ) {
        matrices.pop();
    }
}
