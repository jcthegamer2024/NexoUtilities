---
icon: cube
---

# Slab Hitboxes for Furniture

Slab hitboxes are available in NexoUtilities 1.5 and later.

Use vanilla slabs to give Nexo furniture half-block collision. Bottom and top slab hitboxes provide collision in the lower or upper half of a block. Use either type independently or combine them at different offsets within the same furniture item.

{% hint style="warning" %}
The bundled resource pack makes **all petrified oak slabs** transparent, including ordinary builds and double slabs. To keep your current slab models, set `auto_inject_pack` to `false` before enabling the module.
{% endhint %}

### Enable the module

Install [Nexo and NexoUtilities on Paper](installation.md). In `plugins/NexoUtilities/config.yml`, edit `slab_hitboxes` under the existing `modules` section.

```yaml
modules:
  slab_hitboxes:
    enabled: true
    auto_inject_pack: true
```

| Setting            | Default | Effect                                                                                                    |
| ------------------ | ------- | --------------------------------------------------------------------------------------------------------- |
| `enabled`          | `false` | Set to `true` to add slab hitboxes when players place furniture.                                          |
| `auto_inject_pack` | `true`  | Optional. Installs `nu_resources.zip` in `plugins/Nexo/pack/external_packs/` while the module is enabled. |

If you use the bundled pack, set `Pack.import.external_packs` to `true` in `plugins/Nexo/settings.yml`. Other slab materials use their usual models. Collision works with either pack setting.

### Define the hitbox

Add `hitbox` under `Mechanics.furniture` in your Nexo item file. This example furniture item has a bottom slab hitbox at its origin and a top slab hitbox one block along its local X axis. Replace the example model and item model IDs with your own.

```yaml
example_furniture:
  itemname: Example Furniture
  Pack:
    model: example:block/furniture
  Components:
    item_model: example:example_furniture
  Mechanics:
    furniture:
      hardness: 3
      hitbox:
        barriers:
          - 2,0,0
        petrified_oak_slab_bottom:
          - 0,0,0
        petrified_oak_slab_top:
          - 1,0,0
```

For furniture with uniformly lower-half collision, keep only `petrified_oak_slab_bottom` and list both offsets under it.

* Append `_bottom` or `_top` to a vanilla slab material name. You can use either half alone or combine them at different positions.
* Supply at least one integer `x,y,z` offset. Use one list entry per block. The offsets rotate with the furniture when placed.
* Keep every slab target in the furniture's chunk and within the world's build height. Each slab target must be air and the player must have permission to build there.
* Use Nexo's `barrier` or `barriers` keys alongside slab keys to combine full-block and half-block collision. Each slab must occupy a different block from every barrier after rotation. Overlapping positions cancel placement. Nexo handles barrier placement and removal.
* In NexoUtilities 1.5.2 and later, furniture placed on a bottom slab stays aligned with the configured hitbox in the block above. Stacking two bottom-slab hitboxes leaves a half-block gap. For pieces placed before this correction, break and re-place them to update their alignment.

### Apply and test

1. Run [`/nexoutils reloadconfig`](commands.md) to apply the module settings and update the external pack files.
2. Run `/nexo reload all` to load the item definition and rebuild the resource pack. Make sure players accept the updated pack.
3. Place the furniture on the floor in an open area. Test the collision at each configured hitbox position. Changes to the hitbox layout apply to new placements, so break and place existing furniture again to update it.

The module supports player placement on the floor. Plan the orientation before placing the furniture. Rotation after placement and placement through another plugin's API are unsupported.

### Interacting with furniture

| Action                   | Result                                                                                                                                                                 |
| ------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Right-click either slab  | Sends the interaction to Nexo for the whole furniture item.                                                                                                            |
| Middle-click either slab | Picks the furniture item. Survival selects an existing stack or moves it into the hotbar. Creative can create a copy.                                                  |
| Mine either slab         | Uses the furniture's Nexo mining settings. If protection checks pass and the Nexo break event succeeds, Nexo handles furniture removal and drops. The addon clears all linked slabs. |

Furniture mining settings for slab hitboxes require NexoUtilities 1.5.1 or later. Set `hardness` and, if needed, `drop.best_tool` under `Mechanics.furniture`. Nexo calculates the time using the furniture settings and the player's tool. Creative breaking remains instant. Run `/nexo reload all` to apply mining settings to existing furniture.

### Troubleshooting

| Symptom                                       | What to check                                                                                                                                                                                              |
| --------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Furniture appears but you can walk through it | Check `modules.slab_hitboxes.enabled`, run both reload commands in order and place a fresh item.                                                                                                           |
| Placement fails near a chunk border           | Move the item further inside the chunk. Check that the rotated offsets are distinct, clear and within the same chunk.                                                                                      |
| The slab is visible through the model         | Check both pack settings and confirm that Nexo imports `nu_resources.zip`. If the server log reports a conflicting zip, choose which pack to keep. The addon preserves manually installed or edited files. |

### Disabling the module

Set `enabled` to `false` and run both reload commands. Existing slabs stay linked to their furniture and still support interaction, pick-block and removal. Turning off either setting removes the addon's managed pack copy, so existing petrified oak slabs may become visible again.

Before uninstalling NexoUtilities, remove furniture that uses slab hitboxes while the addon is still installed. The slabs are real world blocks and can remain behind without the addon's cleanup handler.
