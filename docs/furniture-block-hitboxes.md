---
icon: cube
---

# Furniture Block Hitboxes

**Version requirement:** NexoUtilities `1.4.1-DEV`.

This experimental module adds real vanilla slab blocks to newly player-placed Nexo furniture. A slab supplies its normal collision shape and mining time, and uses the block model from the active resource pack. Mining a hitbox runs Nexo's furniture break event and removal API. Right-clicking forwards the interaction to Nexo's furniture listeners.

Set `modules.furniture-block-hitboxes.enabled` to `true` in `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. Add the slab material and its list of integer offsets to the Nexo item, then run `/nexo reload all`.

```yaml
conveyor_tier_1:
  itemname: Tier 1 Conveyor
  Pack:
    model: originislands:block/overworld/conveyor
  Components:
    item_model: originislands:conveyor_tier_1
  Mechanics:
    furniture:
      hitbox:
        petrified_oak_slab:
          - 0,0,0
```

Use a vanilla slab material name and at least one offset relative to the furniture. Slabs use their default bottom-half block state. Offsets rotate with the initial furniture orientation and must stay within its chunk. Every target must be air, and the player must have build access there.

From `1.4.2-DEV`, middle-clicking an owned slab picks its Nexo furniture item. Creative can create a copy, while survival only selects or moves a stack already in the player's inventory. This also works for existing slab hitboxes when new placements are disabled.

Use these keys on their own under `hitbox`. This module supports manual floor placement. Native hitbox combinations, rotation after placement, and furniture placed programmatically are outside its experimental scope. Replace existing furniture to apply new offsets. Keep the addon installed while any slab hitboxes remain in the world. Disabling the toggle stops new slab placement and keeps break, interaction, and cleanup handling for existing hitboxes.
