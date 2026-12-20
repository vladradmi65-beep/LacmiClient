package com.lacmi.client.core;

import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.ModuleSetting;
import com.lacmi.client.setting.NumberSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Central registry for LacmiClient modules.
 *
 * The registry is initialized exactly once by the Fabric client initializer.
 * Other systems query this class instead of maintaining duplicate module
 * state of their own.
 */
public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {
    }

    public static void initialize() {
        if (!MODULES.isEmpty()) {
            return;
        }

        registerRenderModules();
        registerMiscModules();
        registerCombatModules();
        registerPlayerModules();
        registerPveModules();
    }

    private static void registerRenderModules() {
        register(new Module(
                "watermark",
                "Watermark",
                "LacmiClient logo and version.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "fps",
                "FPS",
                "Show the current frame rate.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "coordinates",
                "Coordinates",
                "Show your current block position.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "totem_counter",
                "TotemCounter",
                "Count totems in your inventory.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        Module cropEsp3D = new Module(
                "crop_esp_3d",
                "CropESP3D",
                "Draw depth-tested 3D outlines around nearby mature crops.",
                ModuleCategory.RENDER,
                true,
                false
        );

        cropEsp3D.addSetting(new NumberSetting(
                "range",
                "Scan range",
                "Horizontal radius used to find mature crops for 3D rendering.",
                6.0D,
                3.0D,
                12.0D,
                1.0D
        ));

        register(cropEsp3D);

        Module ambience = new Module(
                "ambience",
                "Ambience",
                "Apply a client-side brightness override while enabled.",
                ModuleCategory.RENDER,
                true,
                false
        );

        ambience.addSetting(new NumberSetting(
                "brightness",
                "Brightness",
                "Client gamma value applied while Ambience is enabled.",
                12.0D,
                1.0D,
                16.0D,
                1.0D
        ));

        register(ambience);

        Module customHand = new Module(
                "custom_hand",
                "CustomHand",
                "Scale and horizontally offset the first-person item render.",
                ModuleCategory.RENDER,
                true,
                false
        );

        customHand.addSetting(new NumberSetting(
                "scale",
                "Hand scale",
                "Scale of the rendered first-person hand and held item.",
                1.0D,
                0.70D,
                1.30D,
                0.05D
        ));

        customHand.addSetting(new NumberSetting(
                "horizontal_offset",
                "Horizontal offset",
                "Small left-right offset for the first-person hand render.",
                0.0D,
                -0.20D,
                0.20D,
                0.05D
        ));

        register(customHand);

        Module entityEsp = new Module(
                "entity_esp_3d",
                "EntityESP3D",
                "Draw depth-tested 3D outlines around nearby living entities.",
                ModuleCategory.RENDER,
                true,
                false
        );

        entityEsp.addSetting(new NumberSetting(
                "range",
                "Render range",
                "Maximum distance for entity outline rendering.",
                32.0D,
                8.0D,
                64.0D,
                4.0D
        ));

        entityEsp.addSetting(new BooleanSetting(
                "players_only",
                "Players only",
                "Only outline other players when enabled.",
                true
        ));

        register(entityEsp);
    }

    private static void registerMiscModules() {
        register(new Module(
                "quick_commands",
                "QuickCommands",
                "Local shortcuts for commands you choose to send.",
                ModuleCategory.MISC,
                true,
                true
        ));

        Module eventHelper = new Module(
                "event_helper",
                "EventHelper",
                "Read server event announcements and show the suggested event command.",
                ModuleCategory.MISC,
                true,
                true
        );

        eventHelper.addSetting(new BooleanSetting(
                "notify_chat",
                "Chat notification",
                "Write the detected event command into local chat.",
                true
        ));

        eventHelper.addSetting(new BooleanSetting(
                "notify_overlay",
                "Actionbar notification",
                "Also show the detected event in the action bar.",
                false
        ));

        register(eventHelper);

        register(new Module(
                "funtime_helper",
                "FuntimeHelper",
                "A configurable command profile for Funtime servers.",
                ModuleCategory.MISC,
                true,
                false
        ));

        register(new Module(
                "holyworld_helper",
                "HolyWorldHelper",
                "A configurable command profile for HolyWorld servers.",
                ModuleCategory.MISC,
                true,
                false
        ));

        register(new Module(
                "reallyworld_helper",
                "ReallyWorldHelper",
                "A configurable command profile for ReallyWorld servers.",
                ModuleCategory.MISC,
                true,
                false
        ));
    }

    private static void registerCombatModules() {
        Module triggerBot = new Module(
                "trigger_bot",
                "TriggerBot",
                "Attacks a player under the crosshair when the attack key is held.",
                ModuleCategory.COMBAT,
                true,
                false
        );

        triggerBot.addSetting(new NumberSetting(
                "range",
                "Attack range",
                "Maximum distance to the crosshair target.",
                3.5D,
                2.0D,
                5.0D,
                0.5D
        ));

        triggerBot.addSetting(new BooleanSetting(
                "require_attack_key",
                "Require attack key",
                "Only trigger while the normal attack button is held.",
                true
        ));

        register(triggerBot);

        Module aimAssist = new Module(
                "aim_assist",
                "AimAssist",
                "Gently adjusts view rotation toward a visible nearby player.",
                ModuleCategory.COMBAT,
                true,
                false
        );

        aimAssist.addSetting(new NumberSetting(
                "range",
                "Target range",
                "Maximum distance used to find an aim target.",
                4.5D,
                2.0D,
                6.0D,
                0.5D
        ));

        aimAssist.addSetting(new NumberSetting(
                "strength",
                "Aim strength",
                "Maximum rotation change in degrees per client tick.",
                2.5D,
                0.5D,
                8.0D,
                0.5D
        ));

        register(aimAssist);

        Module killAura = new Module(
                "kill_aura",
                "KillAura",
                "Attacks the nearest visible player using normal attack cooldowns.",
                ModuleCategory.COMBAT,
                true,
                false
        );

        killAura.addSetting(new NumberSetting(
                "range",
                "Attack range",
                "Maximum distance to a target player.",
                3.2D,
                2.0D,
                4.5D,
                0.2D
        ));

        killAura.addSetting(new BooleanSetting(
                "require_attack_key",
                "Require attack key",
                "Only attack while the normal attack button is held.",
                true
        ));

        register(killAura);
    }

    private static void registerPlayerModules() {
        Module autoSprint = new Module(
                "auto_sprint",
                "AutoSprint",
                "Sprint while moving forward without holding the sprint key.",
                ModuleCategory.PLAYER,
                true,
                true
        );

        autoSprint.addSetting(new BooleanSetting(
                "only_on_ground",
                "Only on ground",
                "Do not start an automatic sprint while airborne.",
                true
        ));

        autoSprint.addSetting(new BooleanSetting(
                "pause_using_item",
                "Pause while using items",
                "Do not start an automatic sprint while eating or using a bow.",
                true
        ));

        register(autoSprint);

        Module antiAfk = new Module(
                "anti_afk",
                "AntiAFK",
                "Periodically performs a small jump while the player is idle.",
                ModuleCategory.PLAYER,
                true,
                false
        );

        antiAfk.addSetting(new NumberSetting(
                "interval_minutes",
                "Jump interval",
                "Minutes between scheduled idle jumps.",
                5.0D,
                1.0D,
                10.0D,
                1.0D
        ));

        antiAfk.addSetting(new BooleanSetting(
                "only_when_idle",
                "Only when idle",
                "Do not jump while movement keys are being used.",
                true
        ));

        register(antiAfk);

        register(new Module(
                "fly",
                "Fly",
                "Enables flight only when the game or server already grants flight permission.",
                ModuleCategory.PLAYER,
                true,
                false
        ));
    }

    private static void registerPveModules() {
        Module durabilityAlert = new Module(
                "durability_alert",
                "DurabilityAlert",
                "Warn when a damageable inventory item is close to breaking.",
                ModuleCategory.PVE,
                true,
                true
        );

        durabilityAlert.addSetting(new NumberSetting(
                "threshold",
                "Warn below",
                "Remaining durability percentage that triggers a warning.",
                20.0D,
                5.0D,
                50.0D,
                5.0D
        ));

        register(durabilityAlert);

        Module cropAdvisor = new Module(
                "crop_advisor",
                "CropAdvisor",
                "Count mature vanilla crops near your position.",
                ModuleCategory.PVE,
                true,
                true
        );

        cropAdvisor.addSetting(new NumberSetting(
                "range",
                "Scan range",
                "Horizontal block radius used by the crop scan.",
                6.0D,
                3.0D,
                12.0D,
                1.0D
        ));

        register(cropAdvisor);

        Module lowHealthAlert = new Module(
                "low_health_alert",
                "LowHealthAlert",
                "Show a warning when your health becomes low.",
                ModuleCategory.PVE,
                true,
                true
        );

        lowHealthAlert.addSetting(new NumberSetting(
                "threshold",
                "Health threshold",
                "Warn when health falls to this value or lower.",
                8.0D,
                4.0D,
                16.0D,
                2.0D
        ));

        register(lowHealthAlert);

        Module foodAlert = new Module(
                "food_alert",
                "FoodAlert",
                "Warn when your hunger bar is getting low.",
                ModuleCategory.PVE,
                true,
                true
        );

        foodAlert.addSetting(new NumberSetting(
                "threshold",
                "Food threshold",
                "Warn when the food level falls to this value or lower.",
                8.0D,
                2.0D,
                16.0D,
                2.0D
        ));

        register(foodAlert);

        Module autoMine = new Module(
                "auto_mine",
                "AutoMine",
                "Continuously mines the block currently under the crosshair.",
                ModuleCategory.PVE,
                true,
                false
        );

        autoMine.addSetting(new NumberSetting(
                "range",
                "Mining range",
                "Maximum distance from the player's eyes to the target block.",
                5.0D,
                3.0D,
                6.0D,
                0.5D
        ));

        autoMine.addSetting(new BooleanSetting(
                "require_attack",
                "Require attack key",
                "Only mine while the normal attack key is held.",
                false
        ));

        register(autoMine);

        Module autoFarm = new Module(
                "auto_farm",
                "AutoFarm",
                "Harvests visible mature vanilla crops and can replant them.",
                ModuleCategory.PVE,
                true,
                false
        );

        autoFarm.addSetting(new NumberSetting(
                "scan_range",
                "Scan range",
                "Horizontal search range for mature crops.",
                5.0D,
                2.0D,
                8.0D,
                1.0D
        ));

        autoFarm.addSetting(new BooleanSetting(
                "replant",
                "Replant crops",
                "Use matching seeds from the hotbar after harvesting.",
                true
        ));

        register(autoFarm);

        Module nuker = new Module(
                "nuker",
                "Nuker",
                "Mines nearby visible blocks matching the block under the crosshair.",
                ModuleCategory.PVE,
                true,
                false
        );

        nuker.addSetting(new NumberSetting(
                "radius",
                "Radius",
                "Area radius around the selected block.",
                1.0D,
                1.0D,
                2.0D,
                1.0D
        ));

        nuker.addSetting(new BooleanSetting(
                "require_attack",
                "Require attack key",
                "Only perform area mining while the attack key is held.",
                true
        ));

        register(nuker);
    }

    private static void register(Module module) {
        MODULES.add(module);
    }

    public static List<Module> getModules() {
        return List.copyOf(MODULES);
    }

    public static List<Module> getModules(ModuleCategory category) {
        return MODULES.stream()
                .filter(module -> module.getCategory() == category)
                .toList();
    }

    public static Optional<Module> getModule(String id) {
        return MODULES.stream()
                .filter(module -> module.getId().equalsIgnoreCase(id))
                .findFirst();
    }

    public static Optional<ModuleSetting> getSetting(String moduleId, String settingId) {
        return getModule(moduleId)
                .flatMap(module -> module.getSettings()
                        .stream()
                        .filter(setting -> setting.getId().equalsIgnoreCase(settingId))
                        .findFirst());
    }

    public static Optional<BooleanSetting> getBooleanSetting(String moduleId, String settingId) {
        return getSetting(moduleId, settingId)
                .filter(BooleanSetting.class::isInstance)
                .map(BooleanSetting.class::cast);
    }

    public static Optional<NumberSetting> getNumberSetting(String moduleId, String settingId) {
        return getSetting(moduleId, settingId)
                .filter(NumberSetting.class::isInstance)
                .map(NumberSetting.class::cast);
    }

    public static boolean isEnabled(String id) {
        return getModule(id)
                .map(Module::isEnabled)
                .orElse(false);
    }
}
