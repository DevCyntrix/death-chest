---
description: Placeholders for the texts in the configuration file
---

# Placeholders

You can use these placeholders in the texts of the configuration file.

| Placeholder | Description |
| ----------- | ----------- |
| `${player_name}` | Name of the dead player |
| `${player_displayname}` | Display name of the dead player, for example with a prefix. If the player is offline, it is the name |
| `${x}`, `${y}`, `${z}` | Position of the chest |
| `${chest_x}`, `${chest_y}`, `${chest_z}` | The same position |
| `${world}` | Name of the world |
| `${world_alias}` | [Alias](#world-alias) of the world |
| `${duration}` | Time until the chest disappears |
| `${thief_duration}` | Time until the thief protection expires |

The chest is usually at the last safe position of the player. Because of that, its position can be different from the place where the player died.

## Where can I use them?

| Text | Placeholders |
| ---- | ------------ |
| [Hologram](features/holograms.md) | All |
| [Inventory title](features/inventory.md) | All. The title does not change while the chest exists |
| [Player notification](features/player-notification.md) | All |
| [Global notification](features/global-notification.md) | All |
| [Death message](features/change-death-message.md) | `${player_name}`, `${player_displayname}`, `${x}`, `${y}`, `${z}`, `${world}` and `${world_alias}` |

If [PlaceholderAPI](features/placeholder-api.md) is installed, you can also use its placeholders in all of these texts.

You can change the format of the durations with the [duration format](features/duration-format.md).

## World alias

With an alias, players see a readable name instead of the folder name of the world. Worlds without an alias are shown with their name.

```yaml
world-alias:
  world: "World"
  world_nether: "Nether"
  world_the_end: "The End"
```
