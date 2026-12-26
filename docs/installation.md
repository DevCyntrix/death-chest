---
description: How to install and update the plugin
---

# Installation

## Requirements

| | |
| --- | --- |
| Server | Paper or Spigot. Folia is not supported |
| Minecraft | 1.20 or newer |
| Java | 17 or newer. Your Minecraft version may need a newer one |

On Spigot, you need ProtocolLib for the [block break animation](features/block-break-animation.md). Everything else works without another plugin.

## Install the plugin

1. Download the latest version from one of these websites:
   * [Hangar](https://hangar.papermc.io/CyntrixAlgorithm/DeathChest)
   * [SpigotMC](https://www.spigotmc.org/resources/death-chest.101066/)
   * [GitHub](https://github.com/DevCyntrix/death-chest/releases/latest)
2. Move the jar file to the `plugins` folder of your server
3. Restart the server

To test it, die with at least one item in your inventory. Without items no chest spawns.

## Updates

The plugin checks every 30 minutes for a new version on Hangar. By default, it downloads the new version and the server installs it with the next restart. Players with the permission `deathchest.update` are notified.

You can change it in the [configuration file](configuration.md):

```yaml
update-checker: true # Set this value to false to disable the update check
auto-update: true    # Set this value to false if you want to install updates yourself
```

New options are not added to your existing configuration file. Read [here](configuration.md#new-options-after-an-update) how you get them.
