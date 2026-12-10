# Directional blocks

Set `modules.directional-blocks.enabled` to `true` in
`plugins/NexoUtilities/config.yml`. Run `/nexoutils reloadconfig` followed by
`/nexo reload all`.

This module adds directional placement for `CHORUSBLOCK` and `STRINGBLOCK`
items. Nexo handles directional note blocks itself.

## Nexo item configuration

Put `directional` under `Mechanics.custom_block`. This example reuses three
already defined string block items. Each referenced item must use the same
block type as its parent.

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

| Mode | Direction keys |
| --- | --- |
| `LOG` | `x`, `y`, `z` |
| `FURNACE` | `north`, `south`, `east`, `west` |
| `BARREL` | `up`, `down`, `north`, `south`, `east`, `west` |
| `DROPPER` | `up`, `down`, `north`, `south`, `east`, `west` |

For a generated direction, omit its `_block` reference. NexoUtilities
rotates the parent model automatically. A `<direction>_model` supplies an
already oriented model, and `<direction>_variation` requests a specific
available slot. Directional string blocks require a single-block definition
without tall, stackable, or random placement.

## Saved variants

`plugins/NexoUtilities/directional-variants.yml` is created when the module
generates a variant. Definitions that reference existing items use those
items' registered slots. Keep the save file in backups and when disabling the
module. Its assignments preserve the identities of previously placed blocks.

Generated variants inherit the parent's drop rules. Pick-block can resolve
uniquely owned variants to the base item. A variant shared by multiple bases
uses Nexo's usual pick-block handling. Wall-mounted pick-block still has a
reported unresolved case.
