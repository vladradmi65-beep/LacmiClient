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

        register(new Module(
                "ambience",
                "Ambience",
                "World colour and time presentation.",
                ModuleCategory.RENDER,
                false,
                false
        ));

        register(new Module(
                "custom_hand",
                "CustomHand",
                "First-person hand rendering options.",
                ModuleCategory.RENDER,
                false,
                false
        ));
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
                "Server-specific convenience tools.",
                ModuleCategory.MISC,
                false,
                false
        ));

        register(new Module(
                "holyworld_helper",
                "HolyWorldHelper",
                "Server-specific convenience tools.",
                ModuleCategory.MISC,
                false,
                false
        ));

        register(new Module(
                "reallyworld_helper",
                "ReallyWorldHelper",
                "Server-specific convenience tools.",
                ModuleCategory.MISC,
                false,
                false
        ));
    }

    private static void registerCombatModules() {
        register(new Module(
                "trigger_bot",
                "TriggerBot",
                "Combat module planned for a later stage.",
                ModuleCategory.COMBAT,
                false,
                false
        ));

        register(new Module(
                "aim_assist",
                "AimAssist",
                "Combat module planned for a later stage.",
                ModuleCategory.COMBAT,
                false,
                false
        ));

        register(new Module(
                "kill_aura",
                "KillAura",
                "Combat module planned for a later stage.",
                ModuleCategory.COMBAT,
                false,
                false
        ));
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

        register(new Module(
                "anti_afk",
                "AntiAFK",
                "Movement automation planned for a later stage.",
                ModuleCategory.PLAYER,
                false,
                false
        ));

        register(new Module(
                "fly",
                "Fly",
                "Movement module planned for a later stage.",
                ModuleCategory.PLAYER,
                false,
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

        register(new Module(
                "auto_mine",
                "AutoMine",
                "Mining automation planned for a later stage.",
                ModuleCategory.PVE,
                false,
                false
        ));

        register(new Module(
                "auto_farm",
                "AutoFarm",
                "Farm automation planned for a later stage.",
                ModuleCategory.PVE,
                false,
                false
        ));

        register(new Module(
                "nuker",
                "Nuker",
                "Area mining planned for a later stage.",
                ModuleCategory.PVE,
                false,
                false
        ));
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
