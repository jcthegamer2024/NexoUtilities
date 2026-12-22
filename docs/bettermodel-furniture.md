---
icon: cube
---

# BetterModel Furniture

{% hint style="warning" %}
**Version requirement:** This module is only available in NexoUtilities 1.4 and later.
{% endhint %}

The integration targets Paper for Minecraft 1.21.10 or later, Nexo 1.30 or later, and the BetterModel API introduced in 2.2.0. Install a BetterModel release that supports your Paper version. BetterModel 3.8.0 advertises support through Minecraft 26.3 and failed to start on Paper 26.4 alpha build 61. Paper 26.4.1 still requires verification with a compatible BetterModel release.

#### Setup

Install BetterModel alongside Nexo and restart Paper. Ensure players receive BetterModel assets through its Nexo pack integration or your existing pack setup.

The module defaults to `false`. To enable it, edit `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`.

```yaml
modules:
  bettermodel-furniture:
    enabled: true
```

Set `enabled` back to `false` and run the same command to restore the standard Nexo furniture visuals.

#### Models and animation states

`bettermodel_id` selects the base blueprint. In Nexo's `states` section use `bettermodel_type` and leave `type` unset for these entries. Nexo parses its own `type` field and rejects BetterModel state names there. Run `/nexo reload all` after editing.

```yaml
terminal:
  itemname: Animated Terminal
  material: PAPER
  Mechanics:
    furniture:
      bettermodel_id: terminal_idle
      hitbox:
        interactions:
          - 0,0,0 1,1
      states:
        power_on:
          bettermodel_type: ANIMATION
          animation: power_on
          lerp_in: 5t
          lerp_out: 5t
          speed: 1.0
          force: true
        damaged:
          bettermodel_type: BETTERMODEL
          blueprint: terminal_damaged
        short_circuit:
          bettermodel_type: BETTERMODEL_ANIM
          blueprint: terminal_damaged
          animation: sparks
          reset_after: 3s
```

| State type         | Effect                               | Required configuration                           |
| ------------------ | ------------------------------------ | ------------------------------------------------ |
| `ANIMATION`        | Plays an animation on the base model | Furniture `bettermodel_id` and state `animation` |
| `BETTERMODEL`      | Swaps the model                      | State `blueprint`                                |
| `BETTERMODEL_ANIM` | Swaps model and plays animation      | State `blueprint` and `animation`                |

Use blueprint and animation names from your BetterModel files. `bettermodel_id` is optional for furniture that shows a BetterModel blueprint only in a `BETTERMODEL` or `BETTERMODEL_ANIM` state. If a blueprint is missing, the native display is kept. A missing animation leaves the selected model visible and logs a warning.

Nexo handles click cycling, `on_sneak`, conditions, `next_after` and `reset_after`. An animation starts when the furniture enters its configured state. BetterModel uses the animation's playback mode from the blueprint, so one-shots can finish and loops continue until the state changes. The next state selects the model. Furniture returns to its base blueprint or regular Nexo item display when no state supplies one.

| Animation option | Default | Effect |
| ---------------- | ------- | ------ |
| `lerp_in` | `0t` | Blend-in duration. |
| `lerp_out` | `0t` | Blend-out duration passed to BetterModel. |
| `speed` | `1.0` | Positive, finite playback speed multiplier. |
| `force` | `true` | Overrides the animation's blueprint override setting. Set `false` to disable the override. |

Blend durations accept ticks (`t`, or a bare number), milliseconds (`ms`), seconds (`s`), minutes (`m`), hours (`h`) and days (`d`). Fractional durations round to the nearest tick.

#### Placement and tracking

The model uses the Nexo furniture's position and facing, with the model anchor rounded down to the nearest block on the Y axis. The blueprint controls model scale and offsets. Native item-display transformations apply to the Nexo display. Nexo and the slab hitbox module continue to manage their respective hitboxes.

Models follow Paper's tracking of the Nexo display. Leaving tracking range removes the visual for that player. Entering range uses the current tracker and does not start the state animation again. Unloading the furniture closes its tracker. Loading it again reconstructs the visual from the saved Nexo state, so an animation in that state can start again.

#### Testing

Use two players to check visibility independently. Cycle into an animated state, check the alignment and playback, then have one player leave tracking range and return while the other remains nearby. Repeat with a diagonal placement and with any slab or barrier hitboxes used by the furniture.
