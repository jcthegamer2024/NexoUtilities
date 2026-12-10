---
icon: pickaxe
---

# StringBlock Breaking Speed

{% hint style="warning" %}
**Version requirement:** This module is only available in NexoUtilities 1.3 and later.
{% endhint %}

#### Enable the module

Set `modules.string-block-breaking-speed.enabled` to `true` in `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`.

#### Item configuration

Set `hardness` and optionally `drop.best_tool` on a `STRINGBLOCK`. Run `/nexo reload all` after editing.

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

#### Behaviour

Hold attack in survival. Nexo calculates duration from hardness and tool and handles the final break and drops. Creative breaks immediately. Hardness of zero or less retains instant breaking; blocks with neither hardness nor a preferred tool retain usual behaviour.
