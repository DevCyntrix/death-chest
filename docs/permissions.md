---
description: All permissions and their default
---

# Permissions

By default, players can only use `/deathchest list`. All other permissions are granted to operators. You need a permission plugin, for example LuckPerms, to give them to other players.

## Commands

| Permission | Description | Default |
| ---------- | ----------- | ------- |
| `deathchest.admin` | Contains all permissions of this table, except `deathchest.command.blacklist` | Operators |
| `deathchest.command.list` | List the locations of the own death chests | Everyone |
| `deathchest.command.history` | List the latest death chests of a player | Operators |
| `deathchest.command.inspect` | View the items of a previous death chest of a player | Operators |
| `deathchest.command.restore` | Restore a previous death chest of a player | Operators |
| `deathchest.command.teleport` | Teleport to the death chests of all players | Operators |
| `deathchest.command.deleteinworld` | Delete all death chests in a world | Operators |
| `deathchest.command.blacklist` | Open the item blacklist | Operators |
| `deathchest.command.reload` | Reload the configuration | Operators |
| `deathchest.command.report` | Create, read and delete reports | Operators |

## Chests

You can change the names of these permissions in the configuration file.

| Permission | Description | Default |
| ---------- | ----------- | ------- |
| `deathchest.stays-forever` | The chests of the player never expire, if the [option](features/expiration.md#chests-which-never-disappear) is enabled | Operators |
| `deathchest.thiefprotected` | The chests of the player are protected, if the [thief protection](features/chest-protection.md) is enabled | Operators |
| `deathchest.thiefprotected.bypass` | Open protected chests of other players | Operators |

## Updates

| Permission | Description | Default |
| ---------- | ----------- | ------- |
| `deathchest.update` | Get a notification about plugin updates | Operators |
