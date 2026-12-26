---
description: Restore death chests which expired or got lost
---

# Chest history

Every death chest of a player is saved immediately after the death and every time a player takes items out. If a chest expired or got lost, for example because of a server crash, an admin can restore it.

## Restore the items of a player

1. Find the chest with `/deathchest history <player>`. The list shows the number, the state and the location of every chest. You can also click on the buttons in the list instead of typing the next commands
2. Check the items with `/deathchest inspect <player> <id>`
3. Restore the chest with `/deathchest restore <player> <id>`

| Command                              | Permission                   | Description                                 |
| ------------------------------------ | ---------------------------- | ------------------------------------------- |
| `/deathchest history <player>`       | `deathchest.command.history` | Lists the latest death chests of the player |
| `/deathchest inspect <player> <id>`  | `deathchest.command.inspect` | Shows the items without taking them out     |
| `/deathchest restore <player> <id>`  | `deathchest.command.restore` | Restores the death chest                    |
| `/deathchest teleport <player> <id>` | `deathchest.command.teleport` | Teleports you next to the death chest      |

The death chests of every player are numbered (1, 2, 3, ...). The number of a chest never changes.

## What is restored?

To avoid duplicated items, only the items which were still in the chest are restored.

| What happened                                                       | Restored items                  |
| ------------------------------------------------------------------- | ------------------------------- |
| The chest expired                                                   | Items which were still in it    |
| The chest was deleted with `/deathchest deleteinworld`              | Items which were still in it    |
| The chest got lost because of a server crash                        | Last known items of the chest   |
| The chest was looted, broken or exploded                            | None, somebody can have them    |
| The chest expired and `drop-items-after-expiration` is enabled      | None, the items were dropped    |
| The chest still exists or has already been restored                 | None                            |

The chest is restored at its previous location or next to it if the location is occupied. The expiration starts again. The history is available since version 3.1.0, older chests are not included.

## Options

```yaml
chest-history:
  enabled: true # Set this value to false to disable the history
  max-chests-per-player: 10 # The oldest chests are deleted if a player has more chests
```

The files are located in the folder `plugins/DeathChest/history`.
