# Chest history

Every death chest of a player is saved immediately after the death. If a chest gets lost, for example because of a server crash, an admin can restore it with all its items.

| Command                              | Permission                   | Description                                 |
| ------------------------------------ | ---------------------------- | ------------------------------------------- |
| `/deathchest history <player>`       | `deathchest.command.history` | Lists the latest death chests of the player |
| `/deathchest restore <player> <id>`  | `deathchest.command.restore` | Restores the death chest                    |

The history shows whether a chest still exists, was removed (looted, destroyed or expired) or got lost. The chest is restored at its previous location or next to it if the location is occupied. The expiration starts again.

{% hint style="warning" %}
The restored chest contains all items the player had at the time of the death, even if some of them have already been taken out. After a server crash, please check first if the player still has the items, because the server may have reset the player to a state before the death.
{% endhint %}

A chest cannot be restored if it still exists or has already been restored. Only chests which were created since this feature was added are available.

```yaml
chest-history:
  enabled: true # Set this value to false to disable the history
  max-chests-per-player: 10 # The oldest chests are deleted if a player has more chests
```

The files are located in the folder `plugins/DeathChest/history`.
