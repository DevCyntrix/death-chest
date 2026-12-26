---
description: This feature protects the chest against thieves
---

# Thief protection

A protected chest can only be opened and broken by its owner and by players with the bypass permission. By default, this feature is disabled.

## Enable the protection

1. Enable it in the configuration file:

   ```yaml
   chest:
     thief-protection:
       enabled: true
   ```
2. Give your players the permission `deathchest.thiefprotected` with a permission plugin, for example LuckPerms. By default, only operators have it
3. Use `/deathchest reload`

Only chests which spawn after that are protected.

## Options

```yaml
chest:
  thief-protection:
    enabled: true
    permission: 'deathchest.thiefprotected'
    bypass-permission: 'deathchest.thiefprotected.bypass'
    expiration: 0
    sound: minecraft:block.chest.locked;1.0;1.0
    message: |-
      &cYou are not permitted to open this chest
```

| Option | Description |
| ------ | ----------- |
| `permission` | The chests of players with this permission are protected |
| `bypass-permission` | Players with this permission can open all chests |
| `expiration` | Time in seconds until everybody can open the chest. `0` means that the protection never expires |
| `sound` | Sound, volume and pitch for the thief. Remove the option to disable it |
| `message` | Message to the thief. Remove the option to disable it |

You can show the remaining time of the protection in the [hologram](holograms.md) with `${thief_duration}`.

## Worlds

You can disable the protection in certain worlds or only enable it in certain worlds. It works like the [world filter](world-filter.md):

```yaml
world-chest-protection-filter:
  filter: blacklist
  worlds:
    - disabled_world
```
