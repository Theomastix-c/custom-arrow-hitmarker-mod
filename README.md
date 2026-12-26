# Custom Hitmarkers

Customizable hitmarkers and hit sounds for your projectiles. A client-side Fabric mod.

**Minecraft 26.4.1 · Fabric · Java 25**

## Features

- **Weapons:** bow, crossbow, trident, snowball and ice ball, each with its own customizable hitmarker style and enable/disable toggle
- **Objects:** end crystals, target blocks, bullseyes, TNT and bells. Each can be disabled, use the hitmarker style of the weapon that triggered it, or have a custom style
- **Targets:** separate toggles to enable or disable hitmarkers for mobs and players
- **Customization:** customize hitmarker design, size, color, sound, volume and pitch
- **Kill marker:** a separate hitmarker that appears when a player eliminates another player or mob.
- **Captions:** display contextual on-screen messages when performing specific actions (e.g. "Hit Slime" when hitting a slime), messages can appear in the center or any corner of the screen.

Snowball, ice ball, end crystal, target block, TNT, bell, kill marker and captions are off by default.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.4.1.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
3. Download the `.jar` from this repository's Releases page and put it in the same folder.

[Mod Menu](https://modrinth.com/mod/modmenu) is optional.

## Settings

Open the settings screen with `/hitmarker`, through Mod Menu, or with a key you set in Options > Controls.
Settings are saved in `config/arrowhitmarker.json`.

## Building

```
./gradlew build
```

The jar appears in `build/libs`.

## Planned

- Captions with distance
- Custom uploaded hitmarkers and sounds

## Issues and license

Report bugs on the Issues page. Released under the MIT License.