---
icon: rocket
---

# Launch Pads

Launch pads are available in NexoUtilities 1.6 and later. Use them to create jump puzzles, bounce platforms or directional routes with Nexo furniture. Launching works server-side with vanilla clients.

### Enable the module

Install [Nexo and NexoUtilities on Paper](installation.md). Launch Pads use the Paper 1.21.10 API and the existing Nexo 1.30 API. Use a Nexo release compatible with your Paper version. The same NexoUtilities jar is intended for Paper 1.21.10 through 26.4.1.

In `plugins/NexoUtilities/config.yml`, set:

```yaml
modules:
  launch-pads:
    enabled: true
```

Run `/nexoutils reloadconfig` to apply the toggle. Run `/nexo reload all` after editing furniture definitions.

### Define a launch pad

Add `launch_pad` under `Mechanics.furniture` in a Nexo item file. This example uses a native barrier as the activation surface. Replace the example model and sound with assets from your pack.

```yaml
example_launch_pad:
  itemname: Launch Pad
  Pack:
    model: example:block/launch_pad
  Components:
    item_model: example:example_launch_pad
  Mechanics:
    furniture:
      hitbox:
        barriers:
          - 0,0,0
      launch_pad:
        vertical_distance: 5.0
        horizontal_distance: 10.0
        direction: FURNITURE
        activation: STEP_ON
        cooldown: 20
        prevent_fall_damage: true
        preserve_velocity: false
        permission: ""
        launch_sound:
          sound: example:launch
          volume: 1.0
          pitch: 1.0
        animation: launch
```

| Option | Default | Effect |
| --- | --- | --- |
| `vertical_distance` | `5.0` | Approximate peak height above launch, in blocks. Set to `0` for a horizontal launch. |
| `horizontal_distance` | `10.0` | Approximate horizontal distance in blocks, assuming unobstructed travel and landing at launch elevation. Set to `0` for a vertical launch. |
| `direction` | `FURNITURE` | `FURNITURE` follows placed yaw, including diagonal rotations. `PLAYER` follows the player's yaw. `NORTH`, `EAST`, `SOUTH` and `WEST` use fixed world directions. |
| `activation` | `STEP_ON` | `STEP_ON` launches on entry. `SNEAK_STEP_ON` requires sneaking on entry. `RIGHT_CLICK` uses the main hand on an interactive furniture hitbox. |
| `cooldown` | `20` | Per-player cooldown across launch pads, in ticks. Set to `0` to allow launches on consecutive ticks. |
| `prevent_fall_damage` | `true` | Protects the launch landing for up to 200 ticks. Landing, teleporting, changing worlds, dying or disconnecting clears protection. |
| `preserve_velocity` | `false` | Adds the launch impulse to existing velocity when enabled. The resulting speed is capped at 3.9 blocks per tick. |
| `permission` | `""` | Optional permission node. An empty value lets any player who may interact use the pad. |
| `launch_sound.sound` | Unset | Optional sound key, required if `launch_sound` is present. Use a vanilla key such as `minecraft:entity.firework_rocket.launch` or a sound registered by your resource pack. Keys without a namespace use `minecraft`. |
| `launch_sound.volume` | `1.0` | Non-negative sound volume multiplier. |
| `launch_sound.pitch` | `1.0` | Sound pitch multiplier from `0.5` to `2.0`. |
| `animation` | `""` | Optional animation name on the furniture's active BetterModel blueprint. |

### Example settings

| Use case | Replace these values under `launch_pad` |
| --- | --- |
| Vertical bounce platform | `vertical_distance: 5.0`, `horizontal_distance: 0.0` |
| Eastbound jump | `vertical_distance: 5.0`, `horizontal_distance: 10.0`, `direction: EAST` |
| Horizontal push in the direction the player faces | `vertical_distance: 0.0`, `horizontal_distance: 5.0`, `direction: PLAYER` |

Step activation uses the top surfaces of native barrier blocks and [NexoUtilities slab hitboxes](furniture-block-hitboxes.md), including multi-block layouts. Step off the furniture before entering it again. Sneaking while already on the pad leaves it idle. Interaction-only hitboxes can use `RIGHT_CLICK`.

For animation, install BetterModel, enable [BetterModel Furniture](bettermodel-furniture.md) and configure `bettermodel_id` or a BetterModel state for the furniture. The active blueprint needs the named animation. Launching still works when BetterModel or its tracker is unavailable.

Distances are estimates based on Minecraft gravity and drag. Horizontal-only pads add no lift and estimate travel using ordinary ground friction. Input, ice, water, obstacles, elevation changes and existing momentum can affect travel. At least one distance must be positive. NexoUtilities logs a warning and skips configurations that need a launch speed above 3.9 blocks per tick.
