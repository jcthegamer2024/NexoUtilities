# BetterModel furniture

Install BetterModel alongside Nexo. Set `modules.bettermodel-furniture.enabled`
to `true` in `plugins/NexoUtilities/config.yml` and run
`/nexoutils reloadconfig`. Ensure players receive BetterModel's model assets
through its Nexo pack integration or your existing pack setup.

## Models and animation states

`bettermodel_id` selects the base blueprint. Inside Nexo's `states` section,
use `bettermodel_type` as shown and leave `type` unset for those entries.
Nexo parses its own `type` field and rejects BetterModel state names there.
Run `/nexo reload all` after editing the item.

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

| `bettermodel_type` | Effect | Required configuration |
| --- | --- | --- |
| `ANIMATION` | Plays an animation on the base model. | Furniture `bettermodel_id` and state `animation`. |
| `BETTERMODEL` | Swaps the model. | State `blueprint`. |
| `BETTERMODEL_ANIM` | Swaps the model and plays an animation. | State `blueprint` and `animation`. |

Use blueprint and animation names from your BetterModel files. Nexo handles
click cycling, `on_sneak`, conditions, `next_after`, and `reset_after`. A state
animation starts when you enter that state. When you leave it, the animation
stops and the next state decides which model to display. If no state supplies
a model, the furniture returns to its base blueprint or regular Nexo item
display.

Nexo handles placement and hitboxes. BetterModel sends the visual model to
players as they enter the furniture's tracking range. To smoke-test it in
game, cycle into a state, check model height and playback, then walk out of
range and back.
