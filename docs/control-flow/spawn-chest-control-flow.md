---
description: When and where a death chest spawns
---

# Spawn chest control flow

## When does no chest spawn?

| Reason | What happens to the items |
| ------ | ------------------------- |
| `keepInventory` is enabled | The player keeps them |
| All items are on the [item blacklist](../features/item-blacklist.md) | They are deleted |
| The world is disabled in the [world filter](../features/world-filter.md) | They drop on the ground |
| The player is [not allowed to build](../features/claim-protections.md) at this place | They drop on the ground |
| There is no room for a chest nearby | They drop on the ground |
| Another plugin cancelled the [PreDeathChestSpawnEvent](../api/events.md#predeathchestspawnevent) | They drop on the ground |

## Where does the chest spawn?

1. At the last safe position of the player. This is the last place where the player was not in the air
2. If this position is 20 blocks or more away (without the height), the chest spawns below the place of death on the ground. The plugin searches up to 20 blocks down
3. If a solid block, a Nether portal or another death chest is in the way, the plugin looks for a free spot nearby

## Diagram

<figure><picture><source srcset="../.gitbook/assets/spawn-control-flow-dark.png" media="(prefers-color-scheme: dark)"><img src="../.gitbook/assets/spawn-control-flow-light.png" alt="The steps from the death of the player to the death chest"></picture><figcaption></figcaption></figure>
