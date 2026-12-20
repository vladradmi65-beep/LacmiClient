package com.lacmi.client.feature.render;

import com.lacmi.client.render.WeatherEffectRenderer;
import com.lacmi.client.render.WinterThemeRenderer;
import net.minecraft.client.MinecraftClient;

/** Advances client-only weather and seasonal visual effects. */
public final class VisualFeatureController {
    private VisualFeatureController() {
    }

    public static void tick(MinecraftClient client) {
        WeatherEffectRenderer.tick(client);
        WinterThemeRenderer.tick();
    }
}
