---
icon: gear
---

# Configuration

All modules are disabled by default.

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
  carpentry-model-overrides:
    enabled: false
  launch-pads:
    enabled: false
  slab_hitboxes:
    enabled: false
    auto_inject_pack: true
```

Edit `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. After enabling directional blocks or editing Nexo item definitions, run `/nexo reload all` to reload items and update the resource pack.

When you enable [slab hitboxes for furniture](furniture-block-hitboxes.md), the bundled pack makes all petrified oak slabs transparent. Set `modules.slab_hitboxes.auto_inject_pack` to `false` to keep your own models. After changing either slab setting, run `/nexoutils reloadconfig` followed by `/nexo reload all`.

After toggling [Carpentry model overrides](carpentry-model-overrides.md), run `/nexoutils reloadconfig` followed by `/nexo reload all` to regenerate the pack.
