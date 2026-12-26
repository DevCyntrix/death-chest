# Global notification

If you want to notify the whole server about the death of a player you can activate this feature. You can also notify the server by using the death message change of this plugin.

{% content-ref url="change-death-message.md" %}
[change-death-message.md](change-death-message.md)
{% endcontent-ref %}

```yaml
# Available Placeholders:
# ${player_name} : shows the player name
# ${player_displayname} : shows the player display name (Maybe with prefix)
# ${x}, ${y}, ${z}, ${world} : shows the coordinates of the death location
# ${world_alias} : shows the alias of the world (see world-alias in the configuration file)
# ${chest_x}, ${chest_y}, ${chest_z} : shows the coordinates of the chest
global-notification:
  enabled: false
  exclude-died-player: false # Set this value to true if the dead player should not get the message
  message: |-
    &7${player_name} died at ${x} ${y} ${z} in ${world}
```

By default this feature is deactivated.
