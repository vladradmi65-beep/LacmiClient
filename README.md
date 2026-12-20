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
- EntityESP3D draws depth-tested boxes around nearby players, or living entities when Players Only is disabled.
- Ambience applies a configurable client gamma value and restores the previous gamma when turned off.
- CustomHand scales and horizontally offsets the first-person held item render.
- World overlays use Fabric's AFTER_ENTITIES render callback and the normal depth-tested line layer; boxes are occluded by terrain.

### PVE
- AutoMine continuously mines the block under the crosshair and supports an optional require-attack-key setting.
- AutoFarm searches for visible mature wheat, carrot, potato and beetroot crops, harvests them through the normal interaction manager and can replant from matching hotbar items.
- Nuker mines visible blocks matching the selected block inside a small configurable radius. It can be restricted to while the attack key is held.
- DurabilityAlert checks the player's inventory and warns when a damageable item is close to breaking.
- LowHealthAlert warns when health crosses the configured threshold.
- FoodAlert warns when hunger crosses the configured threshold.
- CropAdvisor counts mature vanilla crops in a configurable radius without harvesting or modifying blocks.
- Mining and farming features use normal client block interaction, respect reach and line of sight, and are disabled by default.

### Misc
- QuickCommands module.
- EventHelper listens for server chat and system messages containing an event announcement and an anarchy number.
- A detected announcement is presented locally as a suggested command, for example `.event anarchy 16`.
- `/lacmi helper next-event` prints the most recently detected suggestion.
- `/lacmi helper event` sends the server command `/event` once when requested; it is not sent automatically.
- FuntimeHelper, HolyWorldHelper and ReallyWorldHelper provide separate user-configurable command profiles.
- Save a shortcut with `/lacmi helper set funtime event /event`.
- Run it with `/lacmi helper run funtime event`; the matching profile module must be enabled in the Misc tab.
- List a profile's shortcuts with `/lacmi helper list funtime`.
- Profile shortcuts are stored in `config/lacmi-server-helpers.properties`; no unknown server-specific commands are assumed.

### Combat
- TriggerBot attacks a visible player under the crosshair when the normal attack key is held.
- AimAssist smoothly adjusts the view toward a visible nearby player while the attack key is held.
- KillAura targets the nearest visible player in range and attacks while the normal attack key is held.
- Combat helpers use the normal client interaction manager and vanilla attack cooldown. They do not bypass server checks or send custom combat packets.
- All Combat modules are disabled by default.

### HUD
- Lacmi watermark.
- FPS.
- Coordinates.
- Totem counter.
- Position data is saved in `config/lacmi-client-hud.properties`.

Move a HUD element from chat:

```text
/lacmi hud set watermark 12 12
/lacmi hud set fps 12 34
/lacmi hud set coords 12 56
/lacmi hud set totems 12 80
/lacmi hud reset
```

### Settings
Each module can expose strongly typed Boolean or Number settings. Up to two settings are shown in its Click GUI card; click the left or right side of a setting row to adjust it.

## Planned
- Stage 6: additional visuals drawn through the project's own Lacmi 2D renderer.
- Stage 7: full feature and rendering checks plus the New Year theme and seasonal effects.

## Build

Use Java 21 and Gradle 8.12 or compatible:

```bash
gradle build
```

The remapped mod jar is generated in `build/libs`.
