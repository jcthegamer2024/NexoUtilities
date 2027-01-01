# NexoUtilities

**Expand what's possible with Nexo.**

![Version](https://img.shields.io/badge/version-1.6-blue?style=flat-square)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.10%2B-4CAF50?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Paper-blue?style=flat-square)
![Dependency](https://img.shields.io/badge/dependency-Nexo-orange?style=flat-square)

NexoUtilities is an unofficial, modular addon for Nexo, extending its capabilities with additional custom block mechanics, advanced furniture functionality, third-party integrations and server administration utilities.

Designed to integrate seamlessly with existing Nexo configurations while giving server owners and content creators greater flexibility.

**[📖 Documentation](https://jcthegamer2024.github.io/docs/nexoutilities/) · [📦 Modrinth](https://modrinth.com/plugin/nexoutilities) · [🐛 Report an Issue](https://github.com/jcthegamer2024/NexoUtilities/issues)**

---

## Features

### 🧱 Custom Block Mechanics

| Feature | Description |
| --- | --- |
| Directional Blocks | Directional placement for STRINGBLOCK and CHORUSBLOCK custom blocks, using familiar Nexo configuration syntax. |
| Custom Breaking Speeds | Support for `hardness` and `drop.best_tool` on STRINGBLOCK items. |
| Carpentry Model Overrides | Custom model templates, geometry, texture layouts and UV locking for Carpentry blocks. |

### 🪑 Furniture Mechanics

| Feature | Description |
| --- | --- |
| Launch Pads | Configurable furniture-based launch mechanics with custom distances, directions and sounds. |
| Slab Hitboxes | More precise furniture collision with top and bottom slab hitboxes. |
| BetterModel Furniture | Integrate animated BetterModel models with Nexo furniture. |

### 🔗 Integrations

| Feature | Description |
| --- | --- |
| BetterModel | Animated furniture models and dynamic model functionality. |
| Jade | Display Nexo custom block information through the companion client-side mod. |
| Carpentry | Custom model overrides and Jade integration for Carpentry blocks. |

### 📊 Server Utilities

Monitor custom block allocations directly from Nexo's live registries, including used and available NOTEBLOCK, STRINGBLOCK and CHORUSBLOCK variations.

![Custom Block Allocation Checker](https://cdn.modrinth.com/data/cached_images/28b119cb52e1548238c89dea57747fe1fffe7227.png)

---

## Getting Started

### Requirements

- Paper 1.21.10 or newer.
- Nexo installed on your server.
- Optional dependencies depending on your enabled modules.

### Installation

1. Download the latest release from Modrinth.
2. Place the NexoUtilities JAR in your server's `plugins` directory.
3. Restart your server.
4. Enable your desired modules in `plugins/NexoUtilities/config.yml`.
5. Follow the relevant module configuration guides in the documentation.

NexoUtilities uses a modular architecture, allowing you to enable only the functionality you need.

## Documentation

The documentation provides installation instructions, configuration examples, compatibility information and detailed guides for every module.

**[Explore the NexoUtilities documentation →](https://jcthegamer2024.github.io/docs/nexoutilities/)**

## Companion Projects

### Jade-Nexo Addon

A companion Fabric mod that allows Jade to display information about Nexo and Carpentry custom blocks through the NexoUtilities bridge.

[View Repository](https://github.com/jcthegamer2024/Jade-Nexo-Addon) · [Download](https://github.com/jcthegamer2024/Jade-Nexo-Addon/releases/latest)

## Feedback & Contributions

Feature suggestions, bug reports and contributions are welcome!

If you encounter an issue, please include your Minecraft, Nexo and NexoUtilities versions, alongside any relevant configuration files and error logs.

[Open an Issue](https://github.com/jcthegamer2024/NexoUtilities/issues)

---

*NexoUtilities is an independent, unofficial addon and is not affiliated with the Nexo development team.*
