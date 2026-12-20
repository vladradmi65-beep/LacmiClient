package com.lacmi.client.core;

import com.lacmi.client.setting.BooleanSetting;
import com.lacmi.client.setting.ModuleSetting;
import com.lacmi.client.setting.ModeSetting;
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
                false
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

        register(new Module(
                "target_hud",
                "TargetHUD",
                "Show the living entity under your crosshair, health and distance.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "armor_hud",
                "ArmorHUD",
                "Show equipped armor items and their durability.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "inventory_hud",
                "InventoryHUD",
                "Show counts for totems, pearls and golden apples.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "potion_hud",
                "PotionHUD",
                "Show active potion effects and remaining duration.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "cooldown_hud",
                "CooldownHUD",
                "Show cooldown state for pearl, wind charge and shield.",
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
                "True 3D world weather particles: snow, blizzard, rain and thunder.",
                ModuleCategory.RENDER,
                true,
                false
        );

        ambience.addSetting(new ModeSetting(
                "weather_mode",
                "Weather",
                "Choose the 3D weather particles around your player. OFF disables weather.",
                "SNOW",
                "OFF",
                "SNOW",
                "BLIZZARD",
                "RAIN",
                "THUNDER"
        ));

        ambience.addSetting(new NumberSetting(
                "intensity",
                "Intensity",
                "Controls the amount of falling snow or rain.",
                1.0D,
                0.5D,
                2.0D,
                0.25D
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

        Module itemEsp = new Module(
                "item_esp_3d",
                "ItemESP3D",
                "Draw depth-tested outlines around nearby dropped items.",
                ModuleCategory.RENDER,
                true,
                false
        );

        itemEsp.addSetting(new NumberSetting(
                "range",
                "Render range",
                "Maximum distance for dropped-item outlines.",
                24.0D,
                8.0D,
                48.0D,
                4.0D
        ));

        itemEsp.addSetting(new BooleanSetting(
                "include_xp",
                "Include XP orbs",
                "Also outline nearby experience orbs.",
                true
        ));

        register(itemEsp);

        Module newYearHat = new Module(
                "new_year_hat",
                "NewYearHat",
                "A festive Santa hat with a white brim, pom-pom and optional snowflakes.",
                ModuleCategory.RENDER,
                true,
                false
        );

        newYearHat.addSetting(new ModeSetting(
                "targets",
                "Targets",
                "Choose whether the Santa hat is drawn above yourself or every player.",
                "SELF",
                "SELF",
                "ALL"
        ));

        newYearHat.addSetting(new BooleanSetting(
                "snowflakes",
                "Snowflakes",
                "Draw small festive snow accents around the hat.",
                true
        ));

        register(newYearHat);

        Module oreEsp = new Module(
                "ore_esp",
                "OreESP",
                "Show outlines around common ores in already loaded nearby chunks.",
                ModuleCategory.RENDER,
                true,
                false
        );

        oreEsp.addSetting(new NumberSetting(
                "range",
                "Scan range",
                "Horizontal scan radius. Only already loaded chunks are inspected.",
                12.0D,
                4.0D,
                16.0D,
                2.0D
        ));

        register(oreEsp);

        register(new Module(
                "region_marker",
                "RGMarker",
                "Save a local RG waypoint when you place diamond, iron, gold or netherite blocks.",
                ModuleCategory.RENDER,
                true,
                true
        ));

        register(new Module(
                "winter_theme",
                "NewYearTheme",
                "Enable the winter and New Year interface decorations.",
                ModuleCategory.RENDER,
                true,
                true
        ));
    }

    private static void registerMiscModules() {
        register(new Module(
                "quick_commands",
                "QuickCommands",
                "Save, list and run your own global commands with /lacmi quick.",
                ModuleCategory.MISC,
                true,
                true
        ));

        register(new Module(
                "macros",
                "Macros",
                "Run your own saved chat messages or server commands with a key press.",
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

        register(new Module(
                "leave_helper",
                "LeaveHelper",
                "Disconnect from the current world with /lacmi leave.",
                ModuleCategory.MISC,
                true,
                true
        ));

        register(new Module(
                "server_helper",
                "UniversalServerHelper",
                "Run command shortcuts you define for any server profile.",
                ModuleCategory.MISC,
                true,
                true
        ));
    }

    private static void registerCombatModules() {
        register(new Module(
                "trigger_bot",
                "TriggerBot",
                "Reserved Combat slot; no automatic attacks are implemented.",
                ModuleCategory.COMBAT,
                false,
                false
        ));

        register(new Module(
                "aim_assist",
                "AimAssist",
                "Reserved Combat slot; no automatic targeting is implemented.",
                ModuleCategory.COMBAT,
                false,
                false
        ));

        register(new Module(
                "kill_aura",
                "KillAura",
                "Reserved Combat slot; no automatic attacks are implemented.",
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

        Module autoTool = new Module(
                "auto_tool",
                "AutoTool",
                "Select the best hotbar mining tool while the normal attack key is held.",
                ModuleCategory.PLAYER,
                true,
                false
        );

        register(autoTool);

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

    public static Optional<ModeSetting> getModeSetting(String moduleId, String settingId) {
        return getSetting(moduleId, settingId)
                .filter(ModeSetting.class::isInstance)
                .map(ModeSetting.class::cast);
    }

    public static boolean isEnabled(String id) {
        return getModule(id)
                .map(Module::isEnabled)
                .orElse(false);
    }
}
