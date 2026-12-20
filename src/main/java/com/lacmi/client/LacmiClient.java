package com.lacmi.client;

import com.lacmi.client.config.HudConfig;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.feature.misc.EventHelper;
import com.lacmi.client.feature.player.PlayerFeatureController;
import com.lacmi.client.feature.pve.PveFeatureController;
import com.lacmi.client.render.CropESP3D;
import com.lacmi.client.render.LacmiRender3D;
import com.lacmi.client.gui.ClickGuiScreen;
import com.lacmi.client.hud.HudManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * Fabric client entry point for LacmiClient.
 *
 * Initialization is separated into module registration, input registration,
 * runtime feature callbacks, HUD rendering and client-only chat commands.
 */
public final class LacmiClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.initialize();
        HudConfig.load();

        registerKeyBindings();
        registerClientTickHandlers();
        registerHudRenderer();
        LacmiRender3D.initialize();
        EventHelper.initialize();
        registerClientCommands();
    }

    private void registerKeyBindings() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lacmi.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.lacmi"
        ));
    }

    private void registerClientTickHandlers() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen instanceof ClickGuiScreen) {
                    client.setScreen(null);
                } else {
                    client.setScreen(new ClickGuiScreen());
                }
            }

            PlayerFeatureController.tick(client);
            PveFeatureController.tick(client);
            CropESP3D.tick(client);
        });
    }

    private void registerHudRenderer() {
        HudRenderCallback.EVENT.register(HudManager::render);
    }

    private void registerClientCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("lacmi")
                    .then(createHudCommand())
                    .then(createHelperCommand())
                    .then(createInfoCommand())
                    .executes(context -> {
                        context.getSource().sendFeedback(Text.literal(
                                "Usage: /lacmi hud set, /lacmi helper help, /lacmi info"
                        ));

                        return 1;
                    }));
        });
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createHudCommand() {
        RequiredArgumentBuilder<FabricClientCommandSource, Integer> yArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, Integer>argument(
                        "y",
                        IntegerArgumentType.integer(0)
                ).executes(context -> {
                    String element = StringArgumentType.getString(context, "element").toLowerCase();
                    int x = IntegerArgumentType.getInteger(context, "x");
                    int y = IntegerArgumentType.getInteger(context, "y");

                    boolean updated = HudConfig.setPosition(element, x, y);

                    if (!updated) {
                        context.getSource().sendFeedback(Text.literal(
                                "Use watermark, fps, coords or totems."
                        ));

                        return 0;
                    }

                    context.getSource().sendFeedback(Text.literal(
                            "Saved " + element + " position: " + x + ", " + y
                    ));

                    return 1;
                });

        RequiredArgumentBuilder<FabricClientCommandSource, Integer> xArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, Integer>argument(
                        "x",
                        IntegerArgumentType.integer(0)
                ).then(yArgument);

        RequiredArgumentBuilder<FabricClientCommandSource, String> elementArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "element",
                        StringArgumentType.word()
                ).then(xArgument);

        return literal("hud")
                .then(literal("set").then(elementArgument))
                .then(literal("reset")
                        .executes(context -> {
                            HudConfig.reset();
                            context.getSource().sendFeedback(Text.literal(
                                    "Lacmi HUD positions reset."
                            ));

                            return 1;
                        }));
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createHelperCommand() {
        return literal("helper")
                .then(literal("event")
                        .executes(context -> sendEventCommand(context.getSource().getClient())))
                .then(literal("next-event")
                        .executes(context -> {
                            String latestCommand = EventHelper.getLatestCommand();

                            if (latestCommand == null) {
                                context.getSource().sendFeedback(Text.literal(
                                        "EventHelper has not detected an event announcement yet."
                                ));

                                return 0;
                            }

                            context.getSource().sendFeedback(Text.literal(
                                    "Latest event suggestion: " + latestCommand
                            ));

                            return 1;
                        }))
                .then(literal("help")
                        .executes(context -> {
                            context.getSource().sendFeedback(Text.literal(
                                    "Lacmi helpers: /lacmi helper event"
                            ));

                            context.getSource().sendFeedback(Text.literal(
                                    "/lacmi helper next-event shows the latest detected event."
                            ));

                            context.getSource().sendFeedback(Text.literal(
                                    "The /event request is sent only when you run the command."
                            ));

                            return 1;
                        }));
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createInfoCommand() {
        return literal("info")
                .executes(context -> {
                    context.getSource().sendFeedback(Text.literal(
                            "LacmiClient 0.1.0 | Minecraft 1.21.4 | Fabric"
                    ));

                    context.getSource().sendFeedback(Text.literal(
                            "GUI: Right Shift | HUD: /lacmi hud set ..."
                    ));

                    return 1;
                });
    }

    private static int sendEventCommand(MinecraftClient client) {
        if (client.player == null || client.player.networkHandler == null) {
            return 0;
        }

        if (!ModuleManager.isEnabled("quick_commands")) {
            return 0;
        }

        client.player.networkHandler.sendChatCommand("event");
        client.player.sendMessage(Text.literal("Lacmi: sent /event"), false);
        return 1;
    }
}
