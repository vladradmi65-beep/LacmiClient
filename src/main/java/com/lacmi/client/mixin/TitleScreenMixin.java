package com.lacmi.client.mixin;

import com.lacmi.client.gui.MainMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void lacmi$addMainMenuButton(CallbackInfo callbackInfo) {
        ButtonWidget button = ButtonWidget.builder(
                Text.literal("LacmiClient"),
                clicked -> MinecraftClient.getInstance().setScreen(new MainMenuScreen())
        ).dimensions(10, 10, 94, 20).build();

        ((ScreenAccessor) this).lacmi$addDrawableChild(button);
    }
}
