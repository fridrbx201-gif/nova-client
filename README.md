# NOVA Client 4.0 (alpha)

Fabric mod for Minecraft 1.21.11. Needs Fabric Loader and Fabric API.

Install: put the JAR from Releases into `.minecraft/mods`.
Build: JDK 21 and Gradle 9.2.1, then `gradle build` (result in `build/libs`).
Run: start the Fabric profile and press P or Right Shift.

Combat modules and other gameplay advantages work in a private single-player world only.

## Status

Not tested in game yet. CI only checks that the project compiles.

| Part | State |
|---|---|
| Mod, ClickGUI, search, favorites, key binds | done |
| HUD editor: move, resize, hide | done for 4 blocks; opacity and per-element colour missing |
| Utility modules, waypoints, quick text, dashboard | done |
| Assistant | simple commands only, not an AI |
| Animations, icons, replay, theme store, plugins, cloud | not implemented |
| Windows launcher (installs a profile for the official launcher) | first version, not tested |
