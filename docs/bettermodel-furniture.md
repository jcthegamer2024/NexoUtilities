---
icon: cube
---

# BetterModel Furniture

{% hint style="warning" %}
**Version requirement:** This module is only available in NexoUtilities 1.4 and later.
{% endhint %}

The module was tested on Paper 26.3 with BetterModel 3.8.0 and Nexo 1.31.
BetterModel 3.8.0 fails to start on Paper 26.4 alpha build 61.

#### Setup

Install BetterModel alongside Nexo. Set `modules.bettermodel-furniture.enabled` to `true` in `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. Ensure players receive BetterModel assets through its Nexo pack integration or your existing pack setup.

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

Use blueprint and animation names from your BetterModel files. Nexo handles click cycling, `on_sneak`, conditions, `next_after` and `reset_after`. Animations start on entering a state and stop on leaving it. The next state determines the model; if no state supplies one, furniture returns to its base blueprint or regular Nexo item display.

#### Testing

Nexo handles placement and hitboxes. BetterModel sends visuals to players entering tracking range. Cycle into a state, check model height and playback, then walk out of range and back.
