# VibrantBlocks

Client-side Fabric mod for Minecraft 1.21 through 26.4 that lets you adjust saturation and lightness for individual blocks from an in-game menu.

## Features
- Press `V` (rebindable) in-game to open the block menu.
- Search any block in your Minecraft version and set its own saturation (`-100%` to `+100%`) and lightness (`-50%` to `+50%`).
- Works on biome-tinted blocks (grass, leaves, vines, ferns, water) and regular block textures without reloading resource packs.
- Toggle individual blocks on or off, reset values, or turn the whole mod off at once.
- Saves settings to `config/vibrantblocks.json`.

## Building
Requires JDK 21 (for 1.21 to 1.21.11) and JDK 25 (for 26.1 to 26.4).

```bash
./gradlew chiseledTest chiseledBuild
```

To pack the 2 combined release JARs (`1.21-1.21.11` and `26.1-26.4`):

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-bundles.ps1
```
