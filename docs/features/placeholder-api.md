---
description: Use Death Chest together with PlaceholderAPI
---

# PlaceholderAPI

If [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) is installed, Death Chest supports it in both directions.

## Use placeholders of other plugins

You can use the placeholders of PlaceholderAPI in the hologram, the inventory title and all messages of Death Chest. You can find the placeholders of Death Chest itself [here](../placeholders.md).

## Use Death Chest in other plugins

| Placeholder | Description |
| ----------- | ----------- |
| `%deathchest_last_location%` | Location of the last death chest of the player |

For example, you can show it in a scoreboard or in a hologram:

<figure><img src="../.gitbook/assets/papi-hologram-with-chest.png" alt="A hologram with the location of the chest"><figcaption><p>The player has a death chest</p></figcaption></figure>

<figure><img src="../.gitbook/assets/papi-hologram-without-chest.png" alt="A hologram with the fallback message"><figcaption><p>The player has no death chest</p></figcaption></figure>

## Change the format

Add these options to the configuration file of **PlaceholderAPI** (`plugins/PlaceholderAPI/config.yml`):

```yaml
expansions:
  DeathChest:
    location_format: '<x> <y> <z> <world>'
    fallback_message: '&cChest not found'
```

`<world>` is replaced with the [alias of the world](../placeholders.md#world-alias).
