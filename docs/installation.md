---
icon: download
---

# Installation

#### Installation

1. Install Nexo on your Paper server.
2. With the server stopped, put the NexoUtilities release jar in `plugins/`. If you build from source, use the jar without the `-plain` suffix.
3. Start the server to generate `plugins/NexoUtilities/config.yml`.
4. Enable the desired [modules](configuration.md) and run `/nexoutils reloadconfig`. For [slab hitboxes](furniture-block-hitboxes.md), choose your resource pack settings before enabling the module.

Run `/version NexoUtilities` to check the installed version and author (JC).

#### Compatibility

NexoUtilities targets Paper 26.3 and compiles against the Paper 1.21.10 API with Java 21 bytecode. Use the Java version required by your server and a compatible Nexo build. BetterModel is required only for the BetterModel furniture module.

The optional [Carpentry Model Overrides](carpentry-model-overrides.md) module requires Carpentry with the relevant block type enabled.

NexoUtilities 1.4 was smoke-tested on Paper 26.4 build 61 (alpha) with Nexo 1.31. Startup, allocation reports, config reload and directional variant registration passed, and the allocation counts matched after a Nexo reload. Client-side gameplay was outside this check.

BetterModel 3.8.0 fails to start on that 26.4 build. Leave the BetterModel furniture module disabled on that pairing. The module was tested separately on Paper 26.3 with Nexo 1.31 and BetterModel 3.8.0.
