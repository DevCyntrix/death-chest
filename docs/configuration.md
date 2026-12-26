---
description: All options of the config.yml
---

# Configuration

The configuration file is located at `plugins/DeathChest/config.yml`. Use `/deathchest reload` after you have changed it.

## Sections

| Section | Description | Default |
| ------- | ----------- | ------- |
| `update-checker`, `auto-update` | [Updates](installation.md#updates) | On |
| `duration-format` | [Format of the remaining time](features/duration-format.md) | `mm:ss` |
| `chest.expiration` | [Time until the chest disappears](features/expiration.md) | 600 seconds |
| `chest.no-expiration-permission` | [Chests which never disappear](features/expiration.md#chests-which-never-disappear) | Off |
| `chest.drop-items-after-expiration` | [Drop the items if the chest expires](features/expiration.md#drop-the-items) | Off |
| `chest.blast-protection` | [Protection against explosions](features/blast-protection.md) | Off |
| `chest.thief-protection` | [Protection against thieves](features/chest-protection.md) | Off |
| `inventory` | [Title and size of the inventory](features/inventory.md) | On |
| `hologram` | [Text above the chest](features/holograms.md) | On |
| `particle` | [Particles around the chest](features/particle-animation.md) | On |
| `break-effect` | [Block break animation](features/block-break-animation.md) | On |
| `player-notification` | [Message to the dead player](features/player-notification.md) | On |
| `global-notification` | [Message to the whole server](features/global-notification.md) | Off |
| `change-death-message` | [Replace or hide the death message](features/change-death-message.md) | Off |
| `world-filter` | [Worlds with death chests](features/world-filter.md) | All worlds |
| `world-chest-protection-filter` | [Worlds with the thief protection](features/chest-protection.md#worlds) | All worlds |
| `world-alias` | [Display names of the worlds](placeholders.md#world-alias) | Names of the default worlds |
| `chest-history` | [Restore previous death chests](features/chest-history.md) | On, 10 chests per player |

Do not change `config-version`. If it doesn't match, the plugin renames your file to `config.yml.old` and creates a new one.

## New options after an update

New options are not added to your existing file. You have two possibilities:

* Copy the missing section from the default configuration below
* Rename your `config.yml` and restart the server. The plugin creates a new file and you can transfer your changes

## Default configuration

This is the default configuration of version 3.1.0. You can find the newest one on [GitHub](https://github.com/DevCyntrix/death-chest/blob/main/src/main/resources/config.yml).

The holograms work without another plugin. The block break animation only needs ProtocolLib on Spigot.

<details>

<summary>config.yml</summary>

```yaml
#
# The Configuration file of Death Chest
#    In this file you can customize the plugin.
#

# I recommend leaving this on true to receive notification if I published an update.
update-checker: true
auto-update: true

# Uses the Duration Format Utils class from the Apache lang dependency
# https://commons.apache.org/proper/commons-lang/apidocs/org/apache/commons/lang3/time/DurationFormatUtils.html
duration-format: 'mm:ss'

chest:
  # The expiration of the chest in seconds.
  # You can deactivate the expiration by setting the value to -1
  expiration: 600
  no-expiration-permission:
    enabled: false
    permission: 'deathchest.stays-forever'
  # If this feature is enabled all caught items will be dropped if the chest has expired.
  drop-items-after-expiration: false
  # Set this option to true if you want to protect the death chests against explosions.
  blast-protection: false

  # This option protects the death chest against thieves if the player has the specific permission and the thief
  # not the bypass permission.
  thief-protection:
    # Set the value to 'true' if you want to activate this feature
    enabled: false
    # To enable the thief protection the player needs this permission
    permission: 'deathchest.thiefprotected'
    # To let the admin bypass the protection he needs this permission
    bypass-permission: 'deathchest.thiefprotected.bypass'
    # To enable the expiration set the number to number greater than 0. The unit of this variable is seconds.
    expiration: 0
    # On this website you can find a list of all sounds which is implemented in SpigotMC
    # @see https://hub.spigotmc.org/javadocs/spigot/org/bukkit/Sound.html
    # If you want to disable the sound or the message, you can delete these options
    sound: minecraft:block.chest.locked;1.0;1.0
    message: |-
      &cYou are not permitted to open this chest

# Here you can modify the inventory which opens when you right-click the death chest. You can use color codes with '&'
# in the title and change the inventory size by changing the size value.
inventory:
  # Here you can use the Placeholder API and
  #   ${player_name}: Name
  #   ${player_displayname}: Displayname
  #   ${duration}: Time left
  title: 'Death Chest'
  # Possible values are: 'constant' and 'flexible'
  # constant: the size of the inventory is always 45 slots large
  # flexible: the size of the inventory depends on the items which had the player in the inventory.
  size: flexible

# This section is for handling the hologram function in this plugin. You can remove this section to disable the feature,
# or you set the 'enabled' option to false
# This feature is only available if you have a supported hologram plugin installed.
hologram:
  # Set the value to 'false' if you want to deactivate this feature
  enabled: true
  # If you add lines you have to increase this value. This values depends on the hologram
  # plugin and the distance between the plugin
  height: 1
  line-height: 0.25
  # Support for ${player_name}: Name
  #             ${player_displayname}: Displayname
  #             ${duration}: Time left
  lines:
    - '&7&lR.I.P'
    - '${player_name}'
    - '&3-&6-&3-&6-&3-&6-&3-'
    - '${duration}'

# This section is for handling the particle function in this plugin. You can remove this section to disable the feature,
# or you set the 'enabled' option to false
particle:
  # Set the value to 'false' if you want to deactivate this feature
  enabled: true
  radius: 1.0
  count: 32
  # Maximum is 20
  speed: 20.0

# This section is for handling the block breaking function in this plugin. You can remove this section to disable the feature,
# or you set the 'enabled' option to false
# This feature is only available if you have ProtocolLib installed.
break-effect:
  # Set the value to 'false' if you want to deactivate this feature
  enabled: true
  view-distance: 20.0

# This section is for handling the notification function in this plugin. You can remove this section to disable the feature,
# or you set the 'enabled' option to false.
# This feature sends a message to the dead player. Here you can inform the player about the chest and their expiration.
# You can send the death coordination by using the placeholders: ${x} ${y}, ${z}, ${world} and ${world_alias}
# Also you can send the chest coordination by using the placeholders: ${chest_x}, ${chest_y} and ${chest_z}
player-notification:
  # Set the value to 'false' if you want to deactivate this feature
  enabled: true
  message: |-
    &7You died. Your items were put into a chest which disappears after &c10 minutes&7! ${x} ${y} ${z}

# Available Placeholders:
# ${player_name} : shows the player name
# ${player_displayname} : shows the player display name (Maybe with prefix)
# ${x}, ${y}, ${z}, ${world} : shows the coordinates of the death location
# ${world_alias} : shows the alias of the world (see world-alias section)
# ${chest_x}, ${chest_y}, ${chest_z} : shows the coordinates of the chest
global-notification:
  # Set the value to 'true' if you want to activate this feature
  enabled: false
  exclude-died-player: false
  message: |-
    &7${player_name} died at ${x} ${y} ${z} in ${world}

# Available Placeholders:
# ${player_name} : shows the player name
# ${player_displayname} : shows the player display name (Maybe with prefix)
# ${x}, ${y}, ${z}, ${world} : shows the coordinates of the death location
# ${world_alias} : shows the alias of the world (see world-alias section)
# (coordinates of the chest isn't available for here)
# To disable the death message change "enabled" to true and remove the message option.
change-death-message:
  # Set the value to 'true' if you want to activate this feature
  enabled: false
  message: |-
    &7${player_name} died at ${x} ${y} ${z} in ${world}

# This section configures the activation of this plugin for specific worlds.
world-filter:
  # Possible values: blacklist, whitelist
  filter: blacklist
  worlds:
    - disabled_world

world-chest-protection-filter:
  filter: blacklist
  worlds:
    - disabled_world

world-alias:
  world: "World"
  world_nether: "Nether"
  world_the_end: "The End"

# This section is for handling the history of the death chests. Every death chest is saved immediately, so an admin can
# restore it if it got lost, for example because of a server crash.
#   /deathchest history <player>
#   /deathchest restore <player> <id>
chest-history:
  # Set the value to 'false' if you want to deactivate this feature
  enabled: true
  # The oldest chests are deleted if a player has more chests
  max-chests-per-player: 10

# Do not touch this!
config-version: 3
# Prints debug messages if property is set to true
debug: false
```

</details>
