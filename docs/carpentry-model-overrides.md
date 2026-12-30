---
description: Use your own model geometry and UVs for Carpentry BARS.
icon: paintbrush
---

# Carpentry Model Overrides

This experimental module lets individual Carpentry BARS items use custom templates for their connected models. It preserves the generated texture bindings and blockstates, including their rotations. Carpentry still handles placement, connectivity and collision.

## Enable the module

Install [Carpentry](https://docs.nexomc.com/addons/carpentry) with BARS enabled. The integration uses the generated model conventions checked against Carpentry 1.6.2. The module defaults to off. Add this setting to `plugins/NexoUtilities/config.yml`.

```yaml
modules:
  carpentry-model-overrides:
    enabled: true
```

Set the BARS item's `Pack.parent_model` to the base resource location for your templates. Use a custom namespace and omit the suffix and file extension.

```yaml
Pack:
  parent_model: sylvarion:block/wrought_iron_bar_template
  texture: sylvarion:blocks/wrought_iron_railings
Mechanics:
  custom_block:
    type: BARS
```

Keep the item's existing texture and any `custom_variation` or `model` settings. Give each overridden BARS item a unique placed model key. A model shared by multiple BARS items keeps its original parents. For the inventory icon, an optional unsuffixed model at the same resource location can supply a custom appearance. With just the six templates, the module uses the item texture for a flat icon.

Existing `Mechanics.carpentry_model_override.parent_model` settings still take precedence when present. Remove that section to switch to the native `Pack.parent_model` setting. Use that legacy section with a separate vanilla or existing `Pack.parent_model` if the item icon needs to render with the module toggled off.

## Add the six templates

Place the following files in Nexo's pack. A resource pack merged into Nexo during generation can supply the same `assets/` paths.

```text
plugins/Nexo/pack/
└── assets/sylvarion/models/block/
    ├── wrought_iron_bar_template_side.json
    ├── wrought_iron_bar_template_side_alt.json
    ├── wrought_iron_bar_template_cap.json
    ├── wrought_iron_bar_template_cap_alt.json
    ├── wrought_iron_bar_template_post.json
    └── wrought_iron_bar_template_post_ends.json
```

Each template needs model elements with faces and the UVs for that part. Use the item's existing texture variables in the face definitions, such as `#bars` for the broad faces and `#edge` for the top, bottom and ends. If you inherit geometry, include the parent model files in the same generated pack. If any template is missing or invalid, NexoUtilities logs a warning for the item and leaves its six generated models with their original parents.

Run `/nexoutils reloadconfig` after changing the toggle, then run `/nexo reload all` to regenerate the pack. Run `/nexo reload all` after editing the item or templates. To go back to the stock BARS setup when disabling the module, restore `Pack.parent_model: block/template_bars` and regenerate.

Check the delivered pack in game with an isolated post, straight runs, exposed ends and junctions. Look at the top and bottom UVs, the connections and collision, and compare with an unconfigured BARS item.

Pack generation was smoke-tested with Carpentry 1.6.2 on Paper 1.21.10 with Nexo 1.30 and on Paper 26.3 with Nexo 1.31 and 1.32-dev. Those checks covered the six model parents, identical texture and blockstate output when toggling the module, and fallback when a template was missing. Client rendering and gameplay still need in-game testing.
