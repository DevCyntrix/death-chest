---
description: All commands of the plugin
---

# Commands

Type `/deathchest help` to see all commands which you can use. All permissions except `deathchest.command.list` are only granted to operators by default.

## For players

| Command | Permission | Description |
| ------- | ---------- | ----------- |
| `/deathchest help` | | Shows all available commands |
| `/deathchest list` | `deathchest.command.list` | Shows the locations of your death chests |

Players with the permission `deathchest.command.teleport` also see a teleport button in `/deathchest list`.

## Chests of a player

| Command | Permission | Description |
| ------- | ---------- | ----------- |
| `/deathchest history <player>` | `deathchest.command.history` | Lists the latest death chests of a player |
| `/deathchest inspect <player> <id>` | `deathchest.command.inspect` | Shows the items of a previous death chest |
| `/deathchest restore <player> <id>` | `deathchest.command.restore` | Restores a previous death chest |
| `/deathchest teleport <player> <id>` | `deathchest.command.teleport` | Teleports you to a death chest. The short form is `tp` |

The page [Chest history](features/chest-history.md) shows how to restore the items of a player.

## Administration

| Command | Permission | Description |
| ------- | ---------- | ----------- |
| `/deathchest reload` | `deathchest.command.reload` | Reloads the configuration |
| `/deathchest blacklist` | `deathchest.command.blacklist` | Opens the [item blacklist](features/item-blacklist.md) |
| `/deathchest deleteinworld <world>` | `deathchest.command.deleteinworld` | Deletes all death chests in a world |

## Reports

A report contains information about your server and helps to find bugs.

| Command | Permission | Description |
| ------- | ---------- | ----------- |
| `/deathchest report create` | `deathchest.command.report` | Creates a report |
| `/deathchest report list` | `deathchest.command.report` | Lists all reports |
| `/deathchest report latest` | `deathchest.command.report` | Shows the latest report |
| `/deathchest report delete <date>` | `deathchest.command.report` | Deletes a report |
| `/deathchest report deleteall` | `deathchest.command.report` | Deletes all reports |
