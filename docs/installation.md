---
icon: download
---

# Installation

### Installation

1. Install Nexo on your Paper server.
2. Put the versioned NexoUtilities jar in `plugins/`. The `-plain` jar is a build artifact.
3. Start the server to generate `plugins/NexoUtilities/config.yml`.
4. Enable the desired modules and run `/nexoutils reloadconfig`.

### Compatibility

NexoUtilities targets Paper 26.3 and compiles against the Paper 1.21.10 API with Java 21 bytecode. Use the Java version required by your server and a compatible Nexo build. BetterModel is required only for the BetterModel furniture module.

NexoUtilities 1.3 was smoke-tested on Paper 26.4 build 57 (alpha) with Nexo 1.31 for startup, allocation reports, config reload and directional variant registration. BetterModel was tested separately on Paper 26.3 with Nexo 1.31 and BetterModel 3.8.0.
