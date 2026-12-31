---
description: Use custom model templates and control UV locking for Carpentry blocks.
icon: paintbrush
---

# Carpentry Model Overrides

This experimental module lets you override the generated model parents or UV locking of individual Carpentry blocks during Nexo pack generation. It preserves the generated texture bindings, model references and rotations. Carpentry continues to handle placement, connectivity, collisions and interactions.

## Enable the module

Install [Carpentry](https://docs.nexomc.com/addons/carpentry) and enable the relevant block types in its config. The module defaults to off. Add this setting to `plugins/NexoUtilities/config.yml`.

```yaml
modules:
  carpentry-model-overrides:
    enabled: true
```

Add `Mechanics.carpentry_model_override.parent_model` to the item that has the Carpentry mechanic. Use a template base resource location without the suffix or `.json` extension. Keep the item's existing `Pack`, `custom_variation` and `model` settings. For doors, add the override to the held item and keep the placed model reference under `custom_block.model`.

```yaml
carved_stair:
  material: PAPER
  Pack:
    parent_model: block/stairs
    texture: sylvarion:block/carved_planks
  Mechanics:
    custom_block:
      type: STAIR
      custom_variation: 1
    carpentry_model_override:
      parent_model: sylvarion:block/carved_stair_template
```

## Add the templates

For the stair example, put `carved_stair_template.json`, `carved_stair_template_inner.json` and `carved_stair_template_outer.json` in `plugins/Nexo/pack/assets/sylvarion/models/block/`. You can also supply them in a resource pack merged into Nexo during generation.

| Carpentry type | Required suffixes on the template base | Generated texture variables | Blockstate selection |
| --- | --- | --- | --- |
| `STAIR` | Unsuffixed, `_inner`, `_outer` | `#bottom`, `#side`, `#top` | Straight, inner and outer shapes. Facing, half and corner handedness control rotation and UV locking. |
| `SLAB` | Unsuffixed, `_top`, `_double` | `#bottom`, `#side`, `#top` for single slabs. `#all` for double slabs, bound to the original bottom texture and also available through the six cube face names. | Bottom, top and double slab states. |
| `DOOR` | `_bottom_left`, `_bottom_left_open`, `_bottom_right`, `_bottom_right_open`, `_top_left`, `_top_left_open`, `_top_right`, `_top_right_open` | `#bottom`, `#top`. The default particle texture follows the half. | Lower or upper half, left or right hinge, closed or open. Facing controls rotation. |
| `TRAPDOOR` | `_bottom`, `_top`, `_open` | `#texture` | Closed bottom, closed top and open. Facing and half determine the rotations of the open model. |
| `BARS` | `_side`, `_side_alt`, `_cap`, `_cap_alt`, `_post`, `_post_ends` | `#bars`, `#edge` | Multipart connections select side, cap and post parts based on neighbouring connections. |

For slabs, keep `slab` in the placed model name, such as `carved_slab`. Carpentry turns it into `carved_double_slab` for the double state. The template file for that state still uses the `_double` suffix.

Provide geometry and UVs for each part. Face definitions can reference the generated texture variables in the table. Include any model files from which your templates inherit in the merged pack. Use unique generated model keys for each configured item. If a required model is shared, missing or invalid, NexoUtilities logs a warning and leaves that item's original models intact.

### Existing BARS configuration

BARS also accepts a custom `Pack.parent_model` when `Mechanics.carpentry_model_override` is absent. The explicit override takes precedence. In this example, the optional `wrought_iron_bar_template.json` controls the held item. With only the six suffixed templates, the module uses a flat inventory icon after a successful override.

```yaml
wrought_iron_bars:
  material: PAPER
  Pack:
    parent_model: sylvarion:block/wrought_iron_bar_template
    texture: sylvarion:block/wrought_iron_railings
  Mechanics:
    custom_block:
      type: BARS
```

To keep the held item working when the module is off, use the explicit override and set `Pack.parent_model` to a vanilla or existing model. To revert the example above to stock BARS, restore `Pack.parent_model: block/template_bars` and regenerate the pack.

## Native custom models

Carpentry 1.6.2 references the configured model directly for chains, grates and lightning rods. All three chain axes use the same model with native blockstate rotations. Lanterns use the standing model and a separate `Mechanics.custom_block.hanging_model` when supplied. Carpentry can also generate the default `_hanging` model when the standing model uses the vanilla lantern template. These types use Carpentry's native model configuration. Carpentry 1.6.2 has no fence or wall types.

## Control UV locking per item

Set `Pack.uvlock` on the item that has the Carpentry mechanic. It works with vanilla parents, native custom models and custom templates from this module. Use `false` to let the UVs rotate with the model, `true` to lock the UVs to the block's axes, or omit the setting to keep Carpentry's defaults for each state. The setting applies to Carpentry's generated variants and multipart models for that item.

```yaml
dark_escalator:
  material: PAPER
  Pack:
    parent_model: block/stairs
    texture: sylvarion:blocks/dark_escalator
    uvlock: false
  Mechanics:
    custom_block:
      type: STAIR
      custom_variation: 2
```

Use one unused stair variation for the item. With `uvlock: false`, a tread texture aligned to the base stair model turns with the stair in each placement direction. The texture and model UVs determine where the grooves and safety markings appear on each face.

## Reload and verify

Run `/nexoutils reloadconfig` after changing the toggle, then run `/nexo reload all` to regenerate the pack. Run `/nexo reload all` after editing an item or its templates.

Automated tests cover the generated model mappings, unchanged texture bindings and blockstates, fallback for missing or invalid templates, existing BARS configuration and listener registration with the module disabled or Carpentry absent. Server pack checks with Carpentry 1.6.2 verified all 17 stair, slab, door and trapdoor models, identical texture bindings and blockstates across toggles, and fallback when a stair template was missing. The checks passed on Paper 1.21.10 and 26.3 with Nexo 1.31, and on Paper 26.3 with Nexo 1.32-dev.

UV lock pack checks verified all 40 stair states per setting, including all facings, halves and shapes, on Paper 1.21.10 with Nexo 1.31 and Paper 26.3 with Nexo 1.32-dev. The checks covered explicit `false` with a vanilla parent, explicit `true` with custom templates, and an unconfigured stair.

In-game verification should cover tread and safety marking alignment in all four facings, stair corners, both slab halves and stacked slabs, both door hinges, open and closed trapdoors and connected bars. Also check placement, interaction and collision with the delivered pack.
