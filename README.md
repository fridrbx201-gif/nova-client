# NOVA Client 4.0 (beta)

Fabric mod for Minecraft Java 1.21.11.

## Install
1. Install Fabric Loader for 1.21.11.
2. Put Fabric API and the NOVA JAR (see Releases) into `.minecraft/mods`.
3. Start the Fabric profile. Right Shift or P opens the menu.

On Windows, `NovaLauncher.exe` does steps 1-2 as a separate "NOVA Client" profile.

## Build
JDK 21 and Gradle 9.2.1: `gradle build`. The JAR is in `build/libs`.

## Menu
Left click: toggle. Right click: bind a key. Middle click: favorite. Wheel: scroll.
The Settings tab has module settings, theme editor, HUD editor, friends, quick text and waypoints.
Death coordinates: enable the `DeathPoint` module (World tab).

## Fair play
Combat assistance, movement boosts, X-Ray and similar work only in a private single-player world.
Check a server's rules before using any client mod there.

## Status
Compiles in CI. Not yet tested in game. Not every module has its own settings.
Not implemented: replay studio, theme store, plugins, cloud sync.
