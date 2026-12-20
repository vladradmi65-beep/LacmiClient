package com.lacmi.client;

import com.lacmi.client.config.HudConfig;
import com.lacmi.client.config.ModuleConfig;
import com.lacmi.client.config.ServerHelperConfig;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.feature.misc.EventHelper;
import com.lacmi.client.feature.misc.MacroManager;
import com.lacmi.client.config.KeyCodeUtil;
import com.lacmi.client.core.ModuleKeybindManager;
import com.lacmi.client.feature.player.PlayerFeatureController;
import com.lacmi.client.feature.render.VisualFeatureController;
import com.lacmi.client.feature.pve.PveFeatureController;
import com.lacmi.client.feature.pve.ResourceAutomationController;
import com.lacmi.client.render.CropESP3D;
import com.lacmi.client.render.LacmiRender3D;
import com.lacmi.client.render.RegionMarkerController;
import com.lacmi.client.render.OreESPScanner;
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
import net.minecraft.client.gui.screen.TitleScreen;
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
    private static boolean hudRendererRegistered;

    @Override
    public void onInitializeClient() {
        ModuleManager.initialize();
        ModuleConfig.load();
        HudConfig.load();
        ServerHelperConfig.load();
        MacroManager.initialize();
        ModuleKeybindManager.load();

        registerKeyBindings();
        registerClientTickHandlers();
        registerHudRenderer();
        LacmiRender3D.initialize();
        EventHelper.initialize();
        RegionMarkerController.initialize();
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

            ModuleKeybindManager.tick(client);
            MacroManager.tick(client);
            PlayerFeatureController.tick(client);
            PveFeatureController.tick(client);
            ResourceAutomationController.tick(client);
            VisualFeatureController.tick(client);
            CropESP3D.tick(client);
            RegionMarkerController.tick(client);
            OreESPScanner.tick(client);
        });
    }

    private void registerHudRenderer() {
        HudRenderCallback.EVENT.register(HudManager::render);
        hudRendererRegistered = true;
    }

    private void registerClientCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("lacmi")
                    .then(createHudCommand())
                    .then(createHelperCommand())
                    .then(createQuickCommands())
                    .then(createInfoCommand())
                    .then(createDiagnosticsCommand())
                    .then(createMacroCommand())
                    .then(createLeaveCommand())
                    .then(createRegionMarkerCommand())
                    .executes(context -> {
                        context.getSource().sendFeedback(Text.literal(
                                "Usage: /lacmi hud set, /lacmi helper help, /lacmi info"
                        ));

                        return 1;
                    }));
        });
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createMacroCommand() {
        RequiredArgumentBuilder<FabricClientCommandSource, String> messageArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "message",
                        StringArgumentType.greedyString()
                ).executes(context -> {
                    String keyName = StringArgumentType.getString(context, "key");
                    String message = StringArgumentType.getString(context, "message");
                    int keyCode = KeyCodeUtil.parse(keyName);

                    if (keyCode < 0 || !MacroManager.setMacro(keyCode, message)) {
                        context.getSource().sendFeedback(Text.literal(
                                "Invalid key or message. Example: /lacmi macro set F6 /spawn"
                        ));
                        return 0;
                    }

                    context.getSource().sendFeedback(Text.literal(
                            "Macro saved: " + KeyCodeUtil.display(keyCode) + " -> " + message
                    ));
                    return 1;
                });

        RequiredArgumentBuilder<FabricClientCommandSource, String> keyArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "key",
                        StringArgumentType.word()
                ).then(messageArgument);

        RequiredArgumentBuilder<FabricClientCommandSource, String> removeKeyArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "key",
                        StringArgumentType.word()
                ).executes(context -> {
                    String keyName = StringArgumentType.getString(context, "key");
                    int keyCode = KeyCodeUtil.parse(keyName);
                    if (keyCode < 0 || !MacroManager.removeMacro(keyCode)) {
                        context.getSource().sendFeedback(Text.literal("No macro found for key " + keyName + "."));
                        return 0;
                    }
                    context.getSource().sendFeedback(Text.literal(
                            "Removed macro on " + KeyCodeUtil.display(keyCode) + "."
                    ));
                    return 1;
                });

        return literal("macro")
                .then(literal("set").then(keyArgument))
                .then(literal("remove").then(removeKeyArgument))
                .then(literal("list").executes(context -> {
                    java.util.Map<Integer, String> macros = MacroManager.getMacros();
                    if (macros.isEmpty()) {
                        context.getSource().sendFeedback(Text.literal("No macros saved."));
                        return 1;
                    }

                    context.getSource().sendFeedback(Text.literal("Saved macros:"));
                    macros.forEach((key, message) -> context.getSource().sendFeedback(
                            Text.literal(KeyCodeUtil.display(key) + " -> " + message)
                    ));
                    return macros.size();
                }))
                .then(literal("help").executes(context -> {
                    context.getSource().sendFeedback(Text.literal(
                            "/lacmi macro set <key> <command-or-message>"
                    ));
                    context.getSource().sendFeedback(Text.literal(
                            "/lacmi macro list | /lacmi macro remove <key>"
                    ));
                    context.getSource().sendFeedback(Text.literal(
                            "Enable the Macros module to trigger saved entries. Each key press runs once."
                    ));
                    return 1;
                }));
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
                                "Use watermark, fps, coords, totems, target, armor, inventory, potions or cooldowns."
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

    private LiteralArgumentBuilder<FabricClientCommandSource> createQuickCommands() {
        RequiredArgumentBuilder<FabricClientCommandSource, String> commandArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "command",
                        StringArgumentType.greedyString()
                ).executes(context -> {
                    String alias = StringArgumentType.getString(context, "alias");
                    String command = StringArgumentType.getString(context, "command");
                    if (!ServerHelperConfig.setCommand("global", alias, command)) {
                        context.getSource().sendFeedback(Text.literal(
                                "Invalid alias or command. Example: /lacmi quick set home /home"
                        ));
                        return 0;
                    }
                    context.getSource().sendFeedback(Text.literal("Saved quick command: " + alias));
                    return 1;
                });

        RequiredArgumentBuilder<FabricClientCommandSource, String> aliasForSet =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "alias",
                        StringArgumentType.word()
                ).then(commandArgument);

        RequiredArgumentBuilder<FabricClientCommandSource, String> aliasForRun =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "alias",
                        StringArgumentType.word()
                ).executes(context -> runQuickCommand(
                        context.getSource().getClient(),
                        StringArgumentType.getString(context, "alias"),
                        context.getSource()
                ));

        return literal("quick")
                .then(literal("set").then(aliasForSet))
                .then(literal("run").then(aliasForRun))
                .then(literal("list").executes(context -> {
                    java.util.Map<String, String> commands = ServerHelperConfig.getCommands("global");
                    if (commands.isEmpty()) {
                        context.getSource().sendFeedback(Text.literal("No quick commands saved."));
                        return 1;
                    }
                    context.getSource().sendFeedback(Text.literal("Saved quick commands:"));
                    commands.forEach((alias, command) -> context.getSource().sendFeedback(
                            Text.literal(alias + " -> /" + command)
                    ));
                    return commands.size();
                }))
                .then(literal("help").executes(context -> {
                    context.getSource().sendFeedback(Text.literal(
                            "/lacmi quick set <alias> <command>"
                    ));
                    context.getSource().sendFeedback(Text.literal(
                            "/lacmi quick run <alias>  |  /lacmi quick list"
                    ));
                    return 1;
                }));
    }

    private int runQuickCommand(
            MinecraftClient client,
            String alias,
            FabricClientCommandSource source
    ) {
        if (!ModuleManager.isEnabled("quick_commands")) {
            source.sendFeedback(Text.literal("Enable QuickCommands in the Misc tab first."));
            return 0;
        }
        if (client.player == null || client.player.networkHandler == null) {
            source.sendFeedback(Text.literal("Join a world before running a quick command."));
            return 0;
        }

        String command = ServerHelperConfig.getCommand("global", alias);
        if (command == null) {
            source.sendFeedback(Text.literal(
                    "Quick command not found. Add it with /lacmi quick set " + alias + " <command>."
            ));
            return 0;
        }

        client.player.networkHandler.sendChatCommand(command);
        client.player.sendMessage(Text.literal("QuickCommand: sent /" + command), false);
        return 1;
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
                .then(createServerHelperSetCommand())
                .then(createServerHelperRunCommand())
                .then(createServerHelperListCommand())
                .then(literal("help")
                        .executes(context -> {
                            context.getSource().sendFeedback(Text.literal(
                                    "Event: /lacmi helper event"
                            ));

                            context.getSource().sendFeedback(Text.literal(
                                    "Latest detected event: /lacmi helper next-event"
                            ));

                            context.getSource().sendFeedback(Text.literal(
                                    "Save a server shortcut: /lacmi helper set <profile> <alias> <command>"
                            ));

                            context.getSource().sendFeedback(Text.literal(
                                    "Run a saved shortcut: /lacmi helper run <profile> <alias>"
                            ));

                            context.getSource().sendFeedback(Text.literal(
                                    "List saved shortcuts: /lacmi helper list <profile>"
                            ));

                            return 1;
                        }));
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createServerHelperSetCommand() {
        RequiredArgumentBuilder<FabricClientCommandSource, String> commandArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "command",
                        StringArgumentType.greedyString()
                ).executes(context -> {
                    String profile = StringArgumentType.getString(context, "profile");
                    String alias = StringArgumentType.getString(context, "alias");
                    String command = StringArgumentType.getString(context, "command");

                    boolean saved = ServerHelperConfig.setCommand(
                            profile,
                            alias,
                            command
                    );

                    if (!saved) {
                        context.getSource().sendFeedback(Text.literal(
                                "Invalid profile, alias or command. Use a profile name with letters, numbers, _ or -."
                        ));

                        return 0;
                    }

                    context.getSource().sendFeedback(Text.literal(
                            "Saved " + profile + " shortcut: " + alias
                    ));

                    return 1;
                });

        RequiredArgumentBuilder<FabricClientCommandSource, String> aliasArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "alias",
                        StringArgumentType.word()
                ).then(commandArgument);

        RequiredArgumentBuilder<FabricClientCommandSource, String> profileArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "profile",
                        StringArgumentType.word()
                ).then(aliasArgument);

        return literal("set").then(profileArgument);
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createServerHelperRunCommand() {
        RequiredArgumentBuilder<FabricClientCommandSource, String> aliasArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "alias",
                        StringArgumentType.word()
                ).executes(context -> {
                    String profile = StringArgumentType.getString(context, "profile");
                    String alias = StringArgumentType.getString(context, "alias");

                    return runServerHelperCommand(
                            context.getSource().getClient(),
                            profile,
                            alias,
                            context.getSource()
                    );
                });

        RequiredArgumentBuilder<FabricClientCommandSource, String> profileArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "profile",
                        StringArgumentType.word()
                ).then(aliasArgument);

        return literal("run").then(profileArgument);
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createServerHelperListCommand() {
        RequiredArgumentBuilder<FabricClientCommandSource, String> profileArgument =
                RequiredArgumentBuilder.<FabricClientCommandSource, String>argument(
                        "profile",
                        StringArgumentType.word()
                ).executes(context -> {
                    String profile = StringArgumentType.getString(context, "profile");
                    java.util.Map<String, String> commands = ServerHelperConfig.getCommands(profile);

                    if (commands.isEmpty()) {
                        context.getSource().sendFeedback(Text.literal(
                                "No shortcuts saved for " + profile + "."
                        ));

                        return 0;
                    }

                    context.getSource().sendFeedback(Text.literal(
                            "Saved " + profile + " shortcuts:"
                    ));

                    commands.forEach((alias, command) ->
                            context.getSource().sendFeedback(Text.literal(
                                    alias + " -> /" + command
                            ))
                    );

                    return commands.size();
                });

        return literal("list").then(profileArgument);
    }

    private int runServerHelperCommand(
            MinecraftClient client,
            String profile,
            String alias,
            FabricClientCommandSource source
    ) {
        if (client.player == null || client.player.networkHandler == null) {
            source.sendFeedback(Text.literal("Join a world before running a server shortcut."));
            return 0;
        }

        if (!ServerHelperConfig.isSupportedProfile(profile)) {
            source.sendFeedback(Text.literal(
                    "Invalid profile. Use 1-24 letters, numbers, _ or -."
            ));

            return 0;
        }

        String moduleId = profile.toLowerCase(java.util.Locale.ROOT) + "_helper";
        if (ModuleManager.getModule(moduleId).isEmpty()) {
            moduleId = "server_helper";
        }

        if (!ModuleManager.isEnabled(moduleId)) {
            String helperName = moduleId.equals("server_helper")
                    ? "UniversalServerHelper"
                    : profile + "Helper";
            source.sendFeedback(Text.literal(
                    "Enable " + helperName + " in the Misc tab first."
            ));

            return 0;
        }

        String command = ServerHelperConfig.getCommand(profile, alias);

        if (command == null) {
            source.sendFeedback(Text.literal(
                    "Shortcut not found. Add it with /lacmi helper set " + profile + " " + alias + " <command>."
            ));

            return 0;
        }

        client.player.networkHandler.sendChatCommand(command);
        client.player.sendMessage(Text.literal(
                "Lacmi " + profile + "Helper: sent /" + command
        ), false);

        return 1;
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createLeaveCommand() {
        return literal("leave").executes(context -> {
            MinecraftClient client = context.getSource().getClient();

            if (!ModuleManager.isEnabled("leave_helper")) {
                context.getSource().sendFeedback(Text.literal(
                        "Enable LeaveHelper in the Misc category first."
                ));
                return 0;
            }

            if (client.world == null) {
                context.getSource().sendFeedback(Text.literal("You are not in a world."));
                return 0;
            }

            client.disconnect();
            client.setScreen(new TitleScreen());
            return 1;
        });
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createRegionMarkerCommand() {
        return literal("rg")
                .then(literal("list").executes(context -> {
                    MinecraftClient client = context.getSource().getClient();
                    if (client.world == null) {
                        context.getSource().sendFeedback(Text.literal("Join a world first."));
                        return 0;
                    }

                    String dimension = client.world.getRegistryKey().getValue().toString();
                    java.util.List<RegionMarkerController.RegionMarker> markers =
                            RegionMarkerController.getMarkers(dimension);

                    if (markers.isEmpty()) {
                        context.getSource().sendFeedback(Text.literal("No Lacmi RG markers in this dimension."));
                        return 1;
                    }

                    context.getSource().sendFeedback(Text.literal("Saved local RG markers:"));
                    for (RegionMarkerController.RegionMarker marker : markers) {
                        var position = marker.position();
                        context.getSource().sendFeedback(Text.literal(
                                marker.material() + " @ " + position.getX() + " "
                                        + position.getY() + " " + position.getZ()
                        ));
                    }
                    return markers.size();
                }))
                .then(literal("clear").executes(context -> {
                    MinecraftClient client = context.getSource().getClient();
                    if (client.world == null) {
                        context.getSource().sendFeedback(Text.literal("Join a world first."));
                        return 0;
                    }

                    String dimension = client.world.getRegistryKey().getValue().toString();
                    int removed = RegionMarkerController.clearDimension(dimension);
                    context.getSource().sendFeedback(Text.literal(
                            "Removed " + removed + " local RG marker(s) from this dimension."
                    ));
                    return 1;
                }))
                .then(literal("clear-all").executes(context -> {
                    int removed = RegionMarkerController.clearAll();
                    context.getSource().sendFeedback(Text.literal(
                            "Removed " + removed + " local RG marker(s)."
                    ));
                    return 1;
                }));
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createDiagnosticsCommand() {
        return literal("diagnostics").executes(context -> {
            java.util.List<com.lacmi.client.core.Module> modules = ModuleManager.getModules();
            long implemented = modules.stream().filter(com.lacmi.client.core.Module::isImplemented).count();
            long enabled = modules.stream()
                    .filter(com.lacmi.client.core.Module::isImplemented)
                    .filter(com.lacmi.client.core.Module::isEnabled)
                    .count();
            long planned = modules.size() - implemented;

            context.getSource().sendFeedback(Text.literal(
                    "Modules: " + modules.size()
                            + " | Implemented: " + implemented
                            + " | Enabled: " + enabled
                            + " | Planned: " + planned
            ));
            context.getSource().sendFeedback(Text.literal(
                    "2D HUD: " + (hudRendererRegistered ? "registered" : "missing")
                            + " | 3D World: " + (LacmiRender3D.isInitialized() ? "registered" : "missing")
            ));
            context.getSource().sendFeedback(Text.literal(
                    "Ambience: " + com.lacmi.client.render.WeatherEffectRenderer.getCurrentMode()
                            + " | NewYearTheme: " + (ModuleManager.isEnabled("winter_theme") ? "ON" : "OFF")
            ));
            return 1;
        });
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> createInfoCommand() {
        return literal("info")
                .executes(context -> {
                    context.getSource().sendFeedback(Text.literal(
                            "LacmiClient 0.1.0 | Minecraft 1.21.4 | Fabric"
                    ));

                    context.getSource().sendFeedback(Text.literal(
                            "GUI: Right Shift | HUD: /lacmi hud set ... | Diagnostics: /lacmi diagnostics"
                    ));

                    return 1;
                });
    }

    private static int sendEventCommand(MinecraftClient client) {
        if (client.player == null || client.player.networkHandler == null) {
            return 0;
        }

        if (!ModuleManager.isEnabled("event_helper")) {
            client.player.sendMessage(Text.literal(
                    "Lacmi EventHelper is disabled. Enable it in the Misc tab."
            ), false);
            return 0;
        }

        client.player.networkHandler.sendChatCommand("event");
        client.player.sendMessage(Text.literal("Lacmi: sent /event"), false);
        return 1;
    }
}
