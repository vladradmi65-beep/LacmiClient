# LacmiClient

A client-side Fabric mod for Minecraft 1.21.4.

## Development stack

- Minecraft 1.21.4
- Fabric Loader 0.16.10
- Fabric API 0.119.4+1.21.4
- Yarn mappings 1.21.4+build.8
- Java 21
- Fabric Loom 1.9.2
- Gradle 8.12

## Current features

### Foundation
- Module registry grouped into Render, Misc, Combat, Player and PVE.
- DropDown-style Click GUI opened with Right Shift.
- Opaque custom interface; no blur pass is rendered behind the menu.
- iOS-inspired Lacmi main menu accessible from the title screen.
- Shared 2D drawing facade in `LacmiRender2D`.
- Dedicated world-space 3D renderer using Fabric `WorldRenderEvents` and Minecraft vertex rendering.

### Player
- AutoSprint with configurable ground-only and item-use conditions.
- AntiAFK performs an occasional idle jump on a configurable timer and can be set to run only while movement keys are idle.
- Fly enables the standard Minecraft flight ability only when the game or server has already set `allowFlying`; it does not grant flight permissions.

### Render
- CropESP3D draws depth-tested 3D outline boxes around nearby mature vanilla crops.
- ItemESP3D draws depth-tested boxes around nearby dropped items and optionally experience orbs.
- Ambience emits true 3D world particles around the local player with OFF, SNOW, BLIZZARD, RAIN and THUNDER modes plus adjustable intensity. There is no flat screen-space weather overlay. It does not change server-side weather or Minecraft's gamma option.
- CustomHand scales and horizontally offsets the first-person held-item render.
- Crop and item overlays use Fabric's AFTER_ENTITIES render callback and the normal depth-tested line layer; boxes are occluded by terrain.
- NewYearTheme adds winter decorations to the Click GUI, main menu and watermark.

### PVE
- AutoMine continuously mines the block under the crosshair and supports an optional require-attack-key setting.
- AutoFarm searches for visible mature wheat, carrot, potato and beetroot crops, harvests them through the normal interaction manager and can replant from matching hotbar items. Missing seeds or failed placement no longer block the farm indefinitely.
- Nuker mines visible blocks matching the selected block inside a small configurable radius. It can be restricted to while the attack key is held.
- DurabilityAlert checks the player's inventory and warns when a damageable item is close to breaking.
- LowHealthAlert warns when health crosses the configured threshold.
- FoodAlert warns when hunger crosses the configured threshold.
- CropAdvisor counts mature vanilla crops in a configurable radius without harvesting or modifying blocks.
- Mining and farming features use normal client block interaction, respect reach and line of sight, and are disabled by default.

### Misc
- QuickCommands stores global shortcuts that work independently of a server profile. Use `/lacmi quick set home /home`, `/lacmi quick run home` and `/lacmi quick list`; QuickCommands must be enabled to run them.
- Macros stores user-defined key-triggered chat messages or commands.
- Configure a macro with `/lacmi macro set F6 /spawn`, list with `/lacmi macro list`, remove with `/lacmi macro remove F6`.
- Enable the Macros module in the Misc category; each macro runs once per key press, never continuously while the key is held.
- EventHelper listens for server chat and system messages containing an event announcement and an anarchy number.
- A detected announcement is presented locally with the actual `/event` command.
- `/lacmi helper event` sends the server command `/event` once when requested; it requires EventHelper to be enabled and does not spam automatically.
- `/lacmi helper next-event` prints the most recently detected event command.
- FuntimeHelper, HolyWorldHelper and ReallyWorldHelper provide separate user-configurable command profiles, and UniversalServerHelper supports any profile name you choose.
- Save a shortcut with `/lacmi helper set myserver event /event`.
- Run it with `/lacmi helper run myserver event`; enable UniversalServerHelper for custom profile names or the matching preset helper in the Misc tab.
- List a profile's shortcuts with `/lacmi helper list myserver`.
- Profile shortcuts are stored in `config/lacmi-server-helpers.properties`; the server still has to recognize the command you send.

### Combat
- The Combat tab and its planned module cards are present in the Click GUI.
- TriggerBot, AimAssist and KillAura remain non-functional placeholders.

### HUD
- Lacmi watermark with FPS and ping.
- Optional standalone FPS panel (off by default to avoid duplicate FPS display).
- Coordinates.
- Totem counter.
- TargetHUD shows the living entity under the crosshair, current health and distance.
- ArmorHUD displays equipped armor slots and stack durability/count overlays.
- InventoryHUD counts totems, pearls, golden apples and enchanted golden apples.
- PotionHUD lists up to five active effects and their remaining duration.
- CooldownHUD shows cooldown state for ender pearls, wind charges and shields.
- Position data is saved in `config/lacmi-client-hud.properties`.

Move a HUD element from chat:

```text
/lacmi hud set watermark 12 12
/lacmi hud set fps 12 34
/lacmi hud set coords 12 56
/lacmi hud set totems 12 80
/lacmi hud set target 12 112
/lacmi hud set armor 300 690
/lacmi hud set inventory 12 176
/lacmi hud set potions 12 202
/lacmi hud set cooldowns 12 284
/lacmi hud reset
```

### Settings
Each module can expose typed Boolean, Number or Mode settings. Up to two settings are shown in its Click GUI card; the full settings page supports scrolling. Module enabled states and all typed setting values are restored from the config at startup.

## Rendering audit and diagnostics
- The Lacmi 2D drawing facade includes rectangles, rounded panels, outlines, gradients and pixel-art snowflakes.
- The HUD callback draws only HUD widgets; weather is emitted as in-world particles and is not a 2D overlay.
- Click GUI cards are clipped and scrollable; tab hitboxes use the same spacing as their rendered labels.
- In the module list, left-click toggles a feature, right-click opens its settings screen, and middle-click waits for a key to bind that module.
- Module keybinds are saved in `config/lacmi-module-keybinds.properties`; macros are saved in `config/lacmi-macros.properties`.
- Module enable states and typed settings (booleans, numbers and modes) are saved in `config/lacmi-modules.properties` and restored at startup.
- Right-clicking the Macros card opens a dedicated macro manager with editable key/action fields and one-click removal.
- `/lacmi diagnostics` reports module counts, enabled and planned modules, HUD/world renderer registration and the selected local weather mode.
- World weather effects and HUD panels are client-side. Server commands only work when the joined server implements them; a client mod cannot grant server permissions or make an unsupported command exist.
- Combat automation cards remain intentionally unimplemented and are shown as SOON rather than appearing functional.

## Build

Use Java 21 and Gradle 8.12 or compatible:

```bash
gradle build
```

The remapped mod jar is generated in `build/libs`.
