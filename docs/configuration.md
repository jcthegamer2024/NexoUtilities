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
  furniture-block-hitboxes:
    enabled: false
```

Edit `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. After enabling directional blocks or editing Nexo item definitions, run `/nexo reload all` to reload items and update the resource pack.
