# Getting started

NexoUtilities is a Paper addon for Nexo. It reports custom block slot usage
and adds four optional modules.

## Installation

1. Install Nexo on your Paper server.
2. Put the NexoUtilities jar in `plugins/`. Use the jar with the version in its
   filename. The `-plain` jar is a build artifact.
3. Start the server to create `plugins/NexoUtilities/config.yml`.
4. Enable the modules you want and run `/nexoutils reloadconfig`.

## Compatibility

NexoUtilities targets Paper 26.3 and compiles against the Paper 1.21.10 API
with Java 21 bytecode. Run the Java version required by your server and choose
a Nexo build compatible with that server. BetterModel is required only for
the [BetterModel furniture module](bettermodel-furniture.md).

NexoUtilities 1.3 was smoke-tested on Paper 26.4 build 57 (alpha) with Nexo
1.31 for startup, allocation reports, config reload, and directional variant
registration. The BetterModel module was tested separately on Paper 26.3
with Nexo 1.31 and BetterModel 3.8.0.

## Module configuration

All four toggles default to `false`. This example shows the default values.

```yaml
modules:
  directional-blocks:
    enabled: false
  string-block-breaking-speed:
    enabled: false
  jade-nexo-bridge:
    enabled: false
  bettermodel-furniture:
    enabled: false
```

Run `/nexoutils reloadconfig` after editing these toggles. After enabling
directional blocks or editing Nexo item definitions, run `/nexo reload all`
to reload Nexo items and update the resource pack. See
[commands and permissions](commands.md) for access requirements and the
[table of contents](SUMMARY.md) for module-specific setup.
