package com.lacmi.client.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {
    }

    public static void initialize() {
        if (!MODULES.isEmpty()) return;

        // Working client-side display modules.
        register(new Module("watermark", "Watermark", "LacmiClient logo and version.", ModuleCategory.RENDER, true, true));
        register(new Module("fps", "FPS", "Show the current frame rate.", ModuleCategory.RENDER, true, true));
        register(new Module("coordinates", "Coordinates", "Show your current block position.", ModuleCategory.RENDER, true, true));

        // Planned entries are visible in the GUI but cannot be enabled yet.
        register(new Module("ambience", "Ambience", "World colour and time presentation.", ModuleCategory.RENDER, false, false));
        register(new Module("custom_hand", "CustomHand", "First-person hand rendering options.", ModuleCategory.RENDER, false, false));

        register(new Module("funtime_helper", "FuntimeHelper", "Server-specific quality-of-life helpers.", ModuleCategory.MISC, false, false));
        register(new Module("holyworld_helper", "HolyWorldHelper", "Server-specific quality-of-life helpers.", ModuleCategory.MISC, false, false));
        register(new Module("reallyworld_helper", "ReallyWorldHelper", "Server-specific quality-of-life helpers.", ModuleCategory.MISC, false, false));

        register(new Module("trigger_bot", "TriggerBot", "Combat automation placeholder.", ModuleCategory.COMBAT, false, false));
        register(new Module("aim_assist", "AimAssist", "Aim assistance placeholder.", ModuleCategory.COMBAT, false, false));
        register(new Module("kill_aura", "KillAura", "Combat module placeholder.", ModuleCategory.COMBAT, false, false));

        register(new Module("anti_afk", "AntiAFK", "Movement automation placeholder.", ModuleCategory.PLAYER, false, false));
        register(new Module("fly", "Fly", "Movement module placeholder.", ModuleCategory.PLAYER, false, false));
        register(new Module("auto_sprint", "AutoSprint", "Sprint convenience placeholder.", ModuleCategory.PLAYER, false, false));

        register(new Module("auto_mine", "AutoMine", "Mining automation placeholder.", ModuleCategory.PVE, false, false));
        register(new Module("auto_farm", "AutoFarm", "Farming automation placeholder.", ModuleCategory.PVE, false, false));
        register(new Module("nuker", "Nuker", "Area mining placeholder.", ModuleCategory.PVE, false, false));
    }

    private static void register(Module module) {
        MODULES.add(module);
    }

    public static List<Module> getModules() {
        return List.copyOf(MODULES);
    }

    public static List<Module> getModules(ModuleCategory category) {
        return MODULES.stream().filter(module -> module.getCategory() == category).toList();
    }

    public static Optional<Module> getModule(String id) {
        return MODULES.stream().filter(module -> module.getId().equalsIgnoreCase(id)).findFirst();
    }

    public static boolean isEnabled(String id) {
        return getModule(id).map(Module::isEnabled).orElse(false);
    }
}
