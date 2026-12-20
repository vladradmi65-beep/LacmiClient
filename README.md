# LacmiClient

A client-side Fabric mod scaffold for Minecraft 1.21.4.

## Stack
- Minecraft 1.21.4
- Fabric Loader 0.16.10
- Fabric API 0.119.4+1.21.4
- Yarn 1.21.4+build.8
- Java 21
- Fabric Loom 1.9.2

## Current foundation
- LacmiClient bootstrap and Right Shift keybind
- DropDown-style Click GUI with Render, Misc, Combat, Player and PVE categories
- Custom iOS-inspired Lacmi main menu, accessible from the vanilla title screen
- Lightweight custom 2D drawing facade (no blur pass)
- Watermark, FPS and coordinates HUD
- HUD positioning commands:
  - /lacmi hud set watermark 12 12
  - /lacmi hud set fps 12 34
  - /lacmi hud set coords 12 56
  - /lacmi hud reset

The Combat, PVE, server-helper and advanced Player entries are registered as planned modules. Their toggles are intentionally disabled until each feature has a proper implementation and testing.

## Build
Use Java 21 and Gradle 8.12 or compatible:
- gradle build

The remapped mod jar is generated in build/libs.
