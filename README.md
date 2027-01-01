# **NexoUtilities**
NexoUtilities is an unofficial Nexo addon for custom block mechanics and allocation reporting.

[Read the documentation](https://jcthegamer2024.github.io/docs/nexoutilities/) for installation, commands, permissions,
and module configuration.

- Directional CustomBlock mechanic for STRINGBLOCK and CHORUSBLOCK types, with identical config syntax as the regular NOTEBLOCK nexo directional configurations. 
  Reads the allocations for all types of custom blocks currently in Nexo.![Nexo CustomBlock Utilisation ](https://cdn.modrinth.com/data/cached_images/28b119cb52e1548238c89dea57747fe1fffe7227.png)
- A set of commands to view the current live usage of the Nexo customBlock types.
- Optional custom breaking speeds for STRINGBLOCK types.
- Optional server-side integration for the JadeNexo Fabric add-on.
- Optional BetterModel furniture and animation states.
- Experimental [Carpentry model overrides](docs/carpentry-model-overrides.md) for bars, stairs, slabs, doors and trapdoors.
- Optional [top and bottom slab hitboxes for Nexo furniture](docs/furniture-block-hitboxes.md).
- Optional [launch pads for Nexo furniture](docs/launch-pads.md).

When building version 1.6 from source, install `build/libs/NexoUtilities-1.6.jar` on the server.

## Reloading module settings

Edit `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`
from the console or with the `nexoutils.command.reloadconfig` permission
(operators by default). Disabling directional placement takes effect immediately.
After enabling it, run `/nexo reload all` to prepare the variants and update
the resource pack. The string block breaking speed and JadeNexo toggles take
effect as soon as the config reloads.

## Slab hitboxes for furniture

Set `modules.slab_hitboxes.enabled` to `true` in `plugins/NexoUtilities/config.yml`.
The bundled pack makes **all petrified oak slabs** transparent. Set
`modules.slab_hitboxes.auto_inject_pack` to `false` to keep your own models.
Follow the [conveyor example](docs/furniture-block-hitboxes.md) to define the
slab positions, then run `/nexoutils reloadconfig` followed by `/nexo reload all`.

## JadeNexo bridge

Set `modules.jade-nexo-bridge.enabled: true` in `plugins/NexoUtilities/config.yml`
and run `/nexoutils reloadconfig`. The module defaults to off. On startup after upgrading,
NexoUtilities adds the missing toggle as `false` to existing configs.

If the standalone JadeNexoBridge plugin is installed, remove its jar before
starting the server with this module enabled. Players keep their JadeNexo Fabric
add-on. Players already online may need to reconnect after enabling the bridge
so the client discovers the query channel. It uses the existing plugin-message protocol to get names and icons
for Nexo note, string and chorus blocks, including with FULL resource-pack
obfuscation. Directional note blocks use the parent item's name and icon.

With Carpentry enabled, the bridge also resolves its custom copper blocks
through Nexo. Players need a [Jade-Nexo client build with Carpentry support](docs/jade-nexo-bridge.md#carpentry).

For a smoke check, use JadeNexo to look at all three block types and a rotated
note block with an obfuscated pack applied. Disable the module and reload the config to
verify the client can no longer query it.

## Directional CustomBlock for other block types
This is an optional module toggleable in _config.yml_ which adds directional placement to CHORUSBLOCK and STRINGBLOCK customBlock types. Uses the familar Nexo directional configuration. Supports LOG, BARREL, FURNACE, and DROPPER modes, with automatic model rotation or existing directional variants. Refer to Nexo's Directional Mechanic documentation for how to lay out the config.

## String block breaking speed

Set `modules.string-block-breaking-speed.enabled: true` in
`plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. The module defaults to off.
On startup after upgrading, NexoUtilities adds the missing toggle as `false`
and preserves existing settings.
In your Nexo item file, use the same
[breaking-speed settings as a note block](https://docs.nexomc.com/mechanics/custom-block-mechanics/noteblock-mechanic#customize-the-breaking-speed)
with `type: STRINGBLOCK`. For example:

```yaml
my_block:
  Mechanics:
    custom_block:
      type: STRINGBLOCK
      model: my_block
      hardness: 20
      drop:
        minimal_type: STONE
        best_tool: PICKAXE
```

Run `/nexo reload all` after editing Nexo items. Hold attack to mine the
block in survival. Nexo calculates the mining time from hardness and the held tool,
and handles the final break and drops. Creative still breaks instantly, and
string blocks that specify neither hardness nor a preferred tool keep their
usual breaking behavior. A hardness of zero or less keeps Nexo's instant-break
behavior.

For a server smoke check, compare bare-hand and preferred-tool mining, release
attack mid-break, test a protected block, and repeat after editing hardness and
reloading Nexo. Check the same block after disabling the module and reloading the config.

## BetterModel furniture

Install BetterModel and set `modules.bettermodel-furniture.enabled` to `true`
in `plugins/NexoUtilities/config.yml`. Run `/nexoutils reloadconfig` to apply
the toggle, and `/nexo reload all` after editing Nexo item definitions.
The module defaults to off.

In `Mechanics.furniture`, `bettermodel_id` is the base BetterModel blueprint.
The built-in `states` section still controls cycling, `on_sneak`, conditions,
`next_after`, and `reset_after`. Use `bettermodel_type` for model swaps because
Nexo's own `type` field only accepts its built-in state types.
Leave `type` unset on each BetterModel state. A state animation plays when you
cycle into that state.

```yaml
animated_terminal:
  itemname: "Animated Terminal"
  material: PAPER
  Mechanics:
    furniture:
      bettermodel_id: terminal
      hitbox:
        barriers:
          - 0,0,0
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

- `ANIMATION` plays on the base model.
- `BETTERMODEL` swaps to another blueprint.
- `BETTERMODEL_ANIM` swaps the blueprint and plays an animation on it.

Leaving a state stops its animation and restores the base blueprint when the
next state does not supply a replacement. Without a base blueprint, the normal
Nexo furniture appearance returns. The furniture uses Nexo's placement and
hitboxes. Use BetterModel's Nexo pack integration or serve the BetterModel
assets through your existing pack setup.

## CustomBlock Allocation Checker
set of commands that reads allocation data directly from Nexo's live custom block registries, showing how many NOTEBLOCK, CHORUSBLOCK, and STRINGBLOCK variations are in use, alongside Nexo's supported maximum amount for each of the variants. The count of this data refreshes whenever you run the command again. This data includes the registered directional variants within the count. It counts allocated custom block states, rather than the blocks placed in the world. 

# 1.3+

## `hardness` and `drop.best_tool` settings on `STRINGBLOCK` items
Using the same item config syntax as note blocks and chorus blocks, NexoUtilities now supports Nexo's `hardness` and `drop.best_tool` settings on `STRINGBLOCK` items.

![StringBlock BreakingSpeed showcase](https://cdn.modrinth.com/data/LqjEj7ka/images/d9594d979792e7861f142bca1cd5e88df8544d21.gif)

The module defaults to off. After setting `modules.string-block-breaking-speed.enabled`
to `true`, run `/nexoutils reloadconfig`.

### Commands
```
/nexoutils allblocks 
```
Reads the allocations for all types of custom blocks currently in Nexo.

```
/nexoutils noteblocks
```
Reads the allocations for noteblock custom blocks currently in Nexo.

```
/nexoutils chorusblocks
```
Reads the allocations for chorusblock custom blocks currently in Nexo.

```
/nexoutils stringblocks
```
Reads the allocations for stringblock custom blocks currently in Nexo.

If you encounter any bugs or would like to suggest new features feel free to add them in the issues tab of the github source! 
