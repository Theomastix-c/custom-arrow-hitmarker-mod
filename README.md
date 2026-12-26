# Custom Hitmarkers

Customizable hitmarkers and hit sounds for your projectiles. A client-side Fabric mod.

**Minecraft 26.4.1 · Fabric · Java 25**

## Features

- **Weapons:** bow, crossbow, trident, snowball and ice ball, each with its own style and on/off toggle
- **Objects:** end crystals, target blocks, bullseyes, TNT and bells, each set to off, the weapon's style or a custom one
- **Targets:** separate toggles for mobs and players
- **Style:** choose the design, size, color, sound, volume and pitch
- **Kill marker:** a separate marker for kills
- **Captions:** on-screen text such as "Bullseye!", in the middle or any corner

Snowball, ice ball, end crystal, TNT, bell, kill marker and captions are off by default.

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

- Distance in captions
- Custom uploaded hitmarkers and sounds

## Issues and license

Report bugs on the Issues page. Released under the MIT License.