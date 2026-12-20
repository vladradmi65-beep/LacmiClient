package com.lacmi.client.feature.render;

import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/**
 * Applies and restores client-only visual options.
 *
 * Ambience changes the local gamma option while active. When disabled, the
 * value captured before activation is restored so the module does not leave
 * the user's video settings modified.
 */
public final class VisualFeatureController {
    private static boolean capturedGamma;
    private static double previousGamma;

    private VisualFeatureController() {
    }

    public static void tick(MinecraftClient client) {
        if (client.options == null) {
            return;
        }

        if (!ModuleManager.isEnabled("ambience")) {
            restoreGamma(client);
            return;
        }

        if (!capturedGamma) {
            previousGamma = client.options.getGamma().getValue();
            capturedGamma = true;
        }

        double brightness = ModuleManager
                .getNumberSetting("ambience", "brightness")
                .map(NumberSetting::getValue)
                .orElse(12.0D);

        client.options.getGamma().setValue(brightness);
    }

    private static void restoreGamma(MinecraftClient client) {
        if (!capturedGamma) {
            return;
        }

        client.options.getGamma().setValue(previousGamma);
        capturedGamma = false;
    }
}
