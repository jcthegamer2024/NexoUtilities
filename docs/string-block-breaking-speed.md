# String block breaking speed

Set `modules.string-block-breaking-speed.enabled` to `true` in
`plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`.

In your Nexo item definition, set `hardness` and optionally `drop.best_tool`
on a `STRINGBLOCK`. Run `/nexo reload all` after changing the item.

```yaml
rock:
  itemname: Rock
  material: PAPER
  Mechanics:
    custom_block:
      type: STRINGBLOCK
      model: example:block/rock
      hardness: 3
      drop:
        best_tool: PICKAXE
        silktouch: false
```

Hold attack to mine the block in survival. Nexo calculates the duration
using the hardness and tool, and handles the final break and drops. Creative
breaks immediately. A hardness of zero or less keeps instant breaking, and
blocks with neither hardness nor a preferred tool use their usual behavior.
