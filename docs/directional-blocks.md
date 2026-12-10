---
icon: cube
---

# Directional Blocks

### Enable the module

Set `modules.directional-blocks.enabled` to `true` in `plugins/NexoUtilities/config.yml`. Run `/nexoutils reloadconfig` followed by `/nexo reload all`.

This adds directional placement for `CHORUSBLOCK` and `STRINGBLOCK`. Nexo handles directional note blocks itself.

### Nexo item configuration

Place `directional` under `Mechanics.custom_block`. Referenced items must use the same block type as the parent.

```yaml
wooden_beam:
  itemname: Wooden Beam
  material: PAPER
  Mechanics:
    custom_block:
      type: STRINGBLOCK
      model: example:block/wooden_beam
      directional:
        type: LOG
        x_block: wooden_beam_x
        y_block: wooden_beam_y
        z_block: wooden_beam_z
```

| Mode      | Direction keys                                 |
| --------- | ---------------------------------------------- |
| `LOG`     | `x`, `y`, `z`                                  |
| `FURNACE` | `north`, `south`, `east`, `west`               |
| `BARREL`  | `up`, `down`, `north`, `south`, `east`, `west` |
| `DROPPER` | `up`, `down`, `north`, `south`, `east`, `west` |

Omit a direction's `_block` reference to generate it automatically by rotating the parent model. `<direction>_model` supplies an already oriented model; `<direction>_variation` requests a specific available slot. Directional string blocks require a single-block definition without tall, stackable or random placement.

### Saved variants

`plugins/NexoUtilities/directional-variants.yml` is created when a variant is generated. Existing item references use their registered slots. Keep this file in backups and when disabling the module: assignments preserve previously placed block identities.

Generated variants inherit parent drop rules. Pick-block resolves uniquely owned variants to the base item; shared variants use Nexo's usual handling. Wall-mounted pick-block has a reported unresolved case.
