package com.lacmi.client.feature.combat;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Client-side combat helpers for the Combat tab.
 *
 * The modules use Minecraft's normal interaction manager and normal player
 * attack cooldown. They do not send custom packets, ignore reach checks or
 * attempt to bypass server-side rules.
 *
 * All three features target visible, living player entities that are not the
 * local player, are not spectators, and are not teammates.
 */
public final class CombatFeatureController {
    private CombatFeatureController() {
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null
                || client.world == null
                || client.interactionManager == null
                || client.currentScreen != null
                || client.player.isUsingItem()) {
            return;
        }

        ClientPlayerEntity player = client.player;

        if (ModuleManager.isEnabled("aim_assist")
                && client.options.attackKey.isPressed()) {
            tickAimAssist(client, player);
        }

        if (ModuleManager.isEnabled("kill_aura")) {
            tickKillAura(client, player);
            return;
        }

        if (ModuleManager.isEnabled("trigger_bot")) {
            tickTriggerBot(client, player);
        }
    }

    private static void tickTriggerBot(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        boolean requireAttackKey = ModuleManager
                .getBooleanSetting("trigger_bot", "require_attack_key")
                .map(BooleanSetting::getValue)
                .orElse(true);

        if (requireAttackKey && !client.options.attackKey.isPressed()) {
            return;
        }

        if (!(client.crosshairTarget instanceof EntityHitResult entityHit)
                || entityHit.getType() != HitResult.Type.ENTITY) {
            return;
        }

        Entity target = entityHit.getEntity();

        double range = ModuleManager
                .getNumberSetting("trigger_bot", "range")
                .map(NumberSetting::getValue)
                .orElse(3.5D);

        if (!(target instanceof PlayerEntity targetPlayer)
                || !isValidTarget(player, targetPlayer, range)) {
            return;
        }

        attackWithVanillaCooldown(client, player, targetPlayer);
    }

    private static void tickAimAssist(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        double range = ModuleManager
                .getNumberSetting("aim_assist", "range")
                .map(NumberSetting::getValue)
                .orElse(4.5D);

        double strength = ModuleManager
                .getNumberSetting("aim_assist", "strength")
                .map(NumberSetting::getValue)
                .orElse(2.5D);

        PlayerEntity target = findNearestPlayer(client, player, range, 75.0D);

        if (target == null) {
            return;
        }

        Rotation rotation = calculateRotation(player, target);

        float yawDifference = MathHelper.wrapDegrees(
                rotation.yaw() - player.getYaw()
        );

        float pitchDifference = MathHelper.wrapDegrees(
                rotation.pitch() - player.getPitch()
        );

        float maximumStep = (float) strength;

        float yawStep = MathHelper.clamp(
                yawDifference,
                -maximumStep,
                maximumStep
        );

        float pitchStep = MathHelper.clamp(
                pitchDifference,
                -maximumStep,
                maximumStep
        );

        player.setYaw(player.getYaw() + yawStep);
        player.setPitch(MathHelper.clamp(
                player.getPitch() + pitchStep,
                -90.0F,
                90.0F
        ));
    }

    private static void tickKillAura(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        boolean requireAttackKey = ModuleManager
                .getBooleanSetting("kill_aura", "require_attack_key")
                .map(BooleanSetting::getValue)
                .orElse(true);

        if (requireAttackKey && !client.options.attackKey.isPressed()) {
            return;
        }

        double range = ModuleManager
                .getNumberSetting("kill_aura", "range")
                .map(NumberSetting::getValue)
                .orElse(3.2D);

        PlayerEntity target = findNearestPlayer(client, player, range, 180.0D);

        if (target == null) {
            return;
        }

        Rotation rotation = calculateRotation(player, target);
        player.setYaw(rotation.yaw());
        player.setPitch(rotation.pitch());

        attackWithVanillaCooldown(client, player, target);
    }

    private static PlayerEntity findNearestPlayer(
            MinecraftClient client,
            ClientPlayerEntity player,
            double range,
            double fieldOfView
    ) {
        PlayerEntity nearest = null;
        double nearestDistanceSquared = range * range;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof PlayerEntity target)
                    || !isValidTarget(player, target, range)) {
                continue;
            }

            Rotation rotation = calculateRotation(player, target);

            float yawDifference = Math.abs(MathHelper.wrapDegrees(
                    rotation.yaw() - player.getYaw()
            ));

            float pitchDifference = Math.abs(rotation.pitch() - player.getPitch());
            double angularDifference = Math.hypot(yawDifference, pitchDifference);

            if (angularDifference > fieldOfView) {
                continue;
            }

            double distanceSquared = player.squaredDistanceTo(target);

            if (distanceSquared < nearestDistanceSquared) {
                nearestDistanceSquared = distanceSquared;
                nearest = target;
            }
        }

        return nearest;
    }

    private static boolean isValidTarget(
            ClientPlayerEntity player,
            PlayerEntity target,
            double maximumRange
    ) {
        if (target == player
                || !target.isAlive()
                || target.isRemoved()
                || target.isSpectator()
                || !target.isAttackable()
                || player.isTeammate(target)) {
            return false;
        }

        if (player.squaredDistanceTo(target) > maximumRange * maximumRange) {
            return false;
        }

        double targetY = target.getY() + target.getHeight() * 0.55D;

        return player.canSee(
                target,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                targetY
        );
    }

    private static Rotation calculateRotation(
            ClientPlayerEntity player,
            LivingEntity target
    ) {
        Vec3d targetPosition = new Vec3d(
                target.getX(),
                target.getY() + target.getHeight() * 0.55D,
                target.getZ()
        );

        Vec3d difference = targetPosition.subtract(player.getEyePos());

        double horizontalLength = Math.sqrt(
                difference.x * difference.x
                        + difference.z * difference.z
        );

        float yaw = (float) Math.toDegrees(
                Math.atan2(difference.z, difference.x)
        ) - 90.0F;

        float pitch = (float) -Math.toDegrees(
                Math.atan2(difference.y, horizontalLength)
        );

        return new Rotation(
                yaw,
                MathHelper.clamp(pitch, -90.0F, 90.0F)
        );
    }

    private static void attackWithVanillaCooldown(
            MinecraftClient client,
            ClientPlayerEntity player,
            PlayerEntity target
    ) {
        if (player.getAttackCooldownProgress(0.0F) < 1.0F) {
            return;
        }

        if (!isValidTarget(player, target, 6.0D)) {
            return;
        }

        client.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        player.resetLastAttackedTicks();
    }

    private record Rotation(float yaw, float pitch) {
    }
}
