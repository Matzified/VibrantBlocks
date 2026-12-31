# VibrantBlocks Changelog

## v1.0.0 (Combined Range JARs)
- Added 2 combined Fabric JARs so you only need two uploads on Modrinth instead of 18:
  - `VibrantBlocks-1.0.0+1.21-1.21.11.jar` (Java 21, covers `1.21` through `1.21.11`)
  - `VibrantBlocks-1.0.0+26.1-26.4.jar` (Java 25, covers `26.1`, `26.1.1`, `26.1.2`, `26.2`, `26.3`, `26.4`)
- Each bundle selects and loads only the compiled code and mixins matching the running Minecraft version (plus the Sodium hook when Sodium is installed).

## v1.0.0 (Sodium Tint Fix)
- Fixed biome tinting (grass, leaves, vines, ferns) not applying when Sodium is installed by hooking Sodium's `ColorProviderRegistry` entries without adding a hard dependency on Sodium.
- Preserves Sodium smooth biome blending and avoids double-tinting water.

## v1.0.0: Initial Multi-Version Release (`1.21` to `26.4`)

> **Tune saturation and lightness per block right inside Minecraft.**  
> No shaders. No resource pack reloads. Client-side only.

---

### What's New
- **In-Game Menu (`V`)**: Rebindable in *Controls > Key Binds* under `VibrantBlocks`.
- **Per-Block Sliders**: Independent **Saturation** (`-100%` to `+100%`) and **Lightness** (`-50%` to `+50%`) controls for every block you add.
- **Live Hybrid Engine**
  - **Biome-tinted blocks** (grass, tall grass, ferns, leaves, vines, water) adjust through Minecraft's tint system.
  - **Regular block textures** (stone, planks, sand, dirt, ores, wool, terracotta, etc.) update live on the GPU atlas from saved original pixels.
- **No Unwanted Bleed**: Editing mixed/composite blocks like `grass_block`, `podzol`, or `bookshelf` won't accidentally recolor plain `dirt` or `oak_planks`.
- **Quick Controls**: Search by block name or ID, filter by `All` / `Tinted` / `Texture`, toggle individual blocks or the whole mod on/off, reset values, or remove blocks anytime.
- **Persistent Config**: Saved automatically to `config/vibrantblocks.json` and survives `F3+T` reloads.

---

### Supported Builds

| Build | Minecraft | Java | Tested Fabric API |
| :--- | :---: | :---: | :--- |
| `1.0.0+26.4` | `26.4` | 25 | `0.169.4+26.4` |
| `1.0.0+26.3` | `26.3` | 25 | `0.170.0+26.3` |
| `1.0.0+26.2` | `26.2` | 25 | `0.161.2+26.2` |
| `1.0.0+26.1.2` | `26.1.2` | 25 | `0.155.5+26.1.2` |
| `1.0.0+26.1.1` | `26.1.1` | 25 | `0.145.4+26.1.1` |
| `1.0.0+26.1` | `26.1` | 25 | `0.145.1+26.1` |
| `1.0.0+1.21.11` | `1.21.11` | 21 | `0.141.7+1.21.11` |
| `1.0.0+1.21.10` | `1.21.10` | 21 | `0.138.4+1.21.10` |
| `1.0.0+1.21.9` | `1.21.9` | 21 | `0.134.1+1.21.9` |
| `1.0.0+1.21.8` | `1.21.8` | 21 | `0.136.1+1.21.8` |
| `1.0.0+1.21.7` | `1.21.7` | 21 | `0.129.0+1.21.7` |
| `1.0.0+1.21.6` | `1.21.6` | 21 | `0.128.2+1.21.6` |
| `1.0.0+1.21.5` | `1.21.5` | 21 | `0.128.2+1.21.5` |
| `1.0.0+1.21.4` | `1.21.4` | 21 | `0.119.4+1.21.4` |
| `1.0.0+1.21.3` | `1.21.3` | 21 | `0.114.1+1.21.3` |
| `1.0.0+1.21.2` | `1.21.2` | 21 | `0.106.1+1.21.2` |
| `1.0.0+1.21.1` | `1.21.1` | 21 | `0.116.19+1.21.1` |
| `1.0.0+1.21` | `1.21` | 21 | `0.102.0+1.21` |

---

### Notes
- **Client-side only**: works on singleplayer and multiplayer without installing anything on the server.
- **Requires:** Fabric Loader `>=0.16.0` and Fabric API.
- **Not included:** Block-entity-rendered blocks (chests, beds, signs, banners, shulker boxes, skulls, decorated pots, bells) are hidden from the picker so every listed block responds.
