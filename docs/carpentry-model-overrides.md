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

Add the optional `carpentry_model_override` section to the existing `Mechanics` section of a BARS item. It requires a `parent_model` resource location without the file extension.

```yaml
Mechanics:
  custom_block:
    type: BARS
  carpentry_model_override:
    parent_model: sylvarion:block/wrought_iron_bar_template
```

Keep the item's existing `Pack` configuration and any `custom_variation` or `model` settings. Give each overridden BARS item a unique placed model key. A model shared by multiple BARS items keeps its original parents.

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

Run `/nexoutils reloadconfig` after changing the toggle, then run `/nexo reload all` to regenerate the pack. Run `/nexo reload all` after editing the item or templates. Disabling the module and regenerating restores Carpentry's default models.

Check the delivered pack in game with an isolated post, straight runs, exposed ends and junctions. Look at the top and bottom UVs, the connections and collision, and compare with an unconfigured BARS item.

Pack generation was smoke-tested with Carpentry 1.6.2 on Paper 1.21.10 with Nexo 1.30 and on Paper 26.3 with Nexo 1.31 and 1.32-dev. Those checks covered the six model parents, identical texture and blockstate output when toggling the module, and fallback when a template was missing. Client rendering and gameplay still need in-game testing.
