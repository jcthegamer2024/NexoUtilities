---
description: Customise Carpentry block shapes and texture alignment.
icon: paintbrush
---

# Carpentry Model Overrides

Use this module when a Carpentry block needs a different shape or texture layout. For example, give connected bars a custom profile, or make a striped stair tread turn with the stair. Carpentry still handles placement, collision, connections and interactions.

## Enable the module

Install [Carpentry](https://docs.nexomc.com/addons/carpentry) and enable the block types you use. The module defaults to off. Enable it in `plugins/NexoUtilities/config.yml`.

```yaml
modules:
  carpentry-model-overrides:
    enabled: true
```

## Use custom model templates

Set `Mechanics.carpentry_model_override.parent_model` on an existing Carpentry item. Give it the base name of your templates without a suffix or `.json`. Keep the item's existing `Pack.parent_model`, texture, `model` and `custom_variation` settings where present. For doors, add the override to the held item's mechanics and keep its placed model reference under `custom_block.model`.

This example uses custom geometry for the placed bars and keeps the standard held-item model.

```yaml
decorative_bars:
  material: PAPER
  Pack:
    parent_model: block/template_bars
    texture: my_pack:block/decorative_bars
  Mechanics:
    custom_block:
      type: BARS
    carpentry_model_override:
      parent_model: my_pack:block/decorative_bars_template
```

Replace `my_pack` with your resource pack namespace. For this example, put the six templates in `plugins/Nexo/pack/assets/my_pack/models/block/`. For instance, the side template is `decorative_bars_template_side.json`. A pack merged into Nexo can supply the same files.

| Type | Required template suffixes | Texture variables |
| --- | --- | --- |
| `BARS` | `_side`, `_side_alt`, `_cap`, `_cap_alt`, `_post`, `_post_ends` | `#bars`, `#edge` |
| `STAIR` | Unsuffixed, `_inner`, `_outer` | `#bottom`, `#side`, `#top` |
| `SLAB` | Unsuffixed, `_top`, `_double` | `#bottom`, `#side`, `#top` for single slabs. `#all` and the six cube face names for double slabs. |
| `DOOR` | `_bottom_left`, `_bottom_left_open`, `_bottom_right`, `_bottom_right_open`, `_top_left`, `_top_left_open`, `_top_right`, `_top_right_open` | `#bottom`, `#top` |
| `TRAPDOOR` | `_bottom`, `_top`, `_open` | `#texture` |

Define each part's geometry and UVs in its template. Include any models the templates inherit from in the merged pack. Use unique placed model keys for configured items. For slabs, keep `slab` in the placed model name so Carpentry can derive a distinct stacked model. If a required model is shared, missing or invalid, the module keeps the item's original models and logs a warning.

Chains, grates, lightning rods and lanterns use Carpentry's own custom model settings. Carpentry 1.6.2 has no fence or wall types.

## Make textures rotate with the block

Set `Pack.uvlock: false` when a directional pattern, such as a ribbed tread, should turn with one stair variation in every facing. Set it to `true` to lock UVs to the block axes, or omit it to keep Carpentry's defaults. This works with or without a custom template.

```yaml
ribbed_stair:
  material: PAPER
  Pack:
    parent_model: block/stairs
    texture: my_pack:block/ribbed_tread
    uvlock: false
  Mechanics:
    custom_block:
      type: STAIR
      custom_variation: 2
```

Use an unused variation for a new item. Keep the existing variation when editing an item already in use.

## Reload and check

After changing the module toggle, run `/nexoutils reloadconfig` followed by `/nexo reload all`. After editing an item or template, run `/nexo reload all`.

Server pack checks verified template replacement and stair UV flags with Carpentry 1.6.2. Check your models and texture alignment in game across the facings and shapes you use.
