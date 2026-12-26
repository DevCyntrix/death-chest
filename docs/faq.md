---
description: Help with common problems
---

# FAQ

<details>

<summary>Why does no chest spawn?</summary>

Check these reasons:

* The player had no items, or all of them are on the [item blacklist](features/item-blacklist.md)
* The game rule `keepInventory` is enabled
* The world is disabled in the [world filter](features/world-filter.md)
* The player is not allowed to build there, see [claim protections](features/claim-protections.md)
* Another plugin prevented the chest

If you can't find the reason, set `debug: true` in the configuration file. The plugin writes every step into the console.

</details>

<details>

<summary>A player lost their items. Can I get them back?</summary>

Yes, if they were still in the chest. The [chest history](features/chest-history.md) restores chests which expired or got lost because of a server crash. It is available since version 3.1.0 and only contains newer chests.

</details>

<details>

<summary>Why can other players open the chests although the thief protection is enabled?</summary>

The dead player needs the permission `deathchest.thiefprotected`. By default, only operators have it. Give it to your players with a permission plugin. It only affects new chests. Read more about the [thief protection](features/chest-protection.md).

</details>

<details>

<summary>Why is the chest not at the place where the player died?</summary>

The chest spawns at the last safe position of the player, so it doesn't hang in the air. If this position is 20 blocks or more away, the plugin uses the ground below the place of death instead. Read more in the [control flow](control-flow/spawn-chest-control-flow.md).

</details>

<details>

<summary>Does the countdown also run when the chunk is not loaded?</summary>

Yes. If the player respawns far away and the chunk is no longer loaded, the time still runs.

</details>

<details>

<summary>Does the plugin support Folia?</summary>

Currently, the plugin does not support Folia, because many functions need to change the world while the plugin is disabled, but this is not possible with Folia.

</details>

<details>

<summary>Where is the option to convert experience points to bottles?</summary>

This feature is not part of the plugin anymore since version 2.1.0. The option `convert-exp-to-bottles` has no effect.

</details>

<details>

<summary>What can I do to remove leftover holograms?</summary>

If there is no chest anymore, the holograms don't disappear and you are using the version 1.\*.\*, you can remove the holograms by standing near them and executing this command:

```
/minecraft:kill @e[type=minecraft:armor_stand,distance=..5]
```

It removes **all** armor stands within 5 blocks, also the ones which don't belong to the plugin.

</details>
