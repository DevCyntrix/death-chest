---
description: A message to the whole server
---

# Global notification

All players and the console get a message if a death chest spawns. By default, this feature is disabled.

```yaml
global-notification:
  enabled: true
  exclude-died-player: false # Set this value to true if the dead player should not get the message
  message: |-
    &7${player_name} died at ${x} ${y} ${z} in ${world}
```

You can use color codes with `&` and all [placeholders](../placeholders.md).

This message is sent in addition to the death message of Minecraft. If you only want one message, [change the death message](change-death-message.md) instead.
