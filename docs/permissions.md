# Permissions

| Permission                         | Description                                                                                                           | Default   |
| ---------------------------------- | --------------------------------------------------------------------------------------------------------------------- | --------- |
| `deathchest.admin`                 | Contains the command permissions, except `deathchest.command.blacklist`                                               | Operators |
| `deathchest.update`                | Notifies the player about plugin updates                                                                              | Operators |
| `deathchest.command.list`          | Permits to list the locations of the own death chests                                                                 | Everyone  |
| `deathchest.command.history`       | Permits to list the latest death chests of a player                                                                   | Operators |
| `deathchest.command.inspect`       | Permits to view the items of a previous death chest of a player                                                       | Operators |
| `deathchest.command.restore`       | Permits to restore a previous death chest of a player                                                                 | Operators |
| `deathchest.command.teleport`      | Permits to teleport to a death chest of a player                                                                      | Operators |
| `deathchest.command.deleteinworld` | Permits to delete all death chests in a world                                                                         | Operators |
| `deathchest.command.blacklist`     | Permits to open the item blacklist                                                                                    | Operators |
| `deathchest.command.reload`        | Permits to reload the configuration                                                                                   | Operators |
| `deathchest.command.report`        | Permits to create, read and delete reports                                                                            | Operators |
| `deathchest.stays-forever`         | The chests of the player never expire (if [no-expiration-permission](features/expiration.md) is enabled)              | Operators |
| `deathchest.thiefprotected`        | The chests of the player are [protected against thieves](features/chest-protection.md) (if the protection is enabled) | Operators |
| `deathchest.thiefprotected.bypass` | Permits to open protected chests of other players                                                                     | Operators |

The names of the last three permissions can be changed in the configuration file.
