---
description: A message to the dead player
---

# Player notification

The dead player gets a message with the position of the chest. By default, this feature is enabled.

```yaml
player-notification:
  enabled: true # Set this value to false if you don't want this feature
  message: |-
    &7You died. Your items were put into a chest which disappears after &c10 minutes&7! ${x} ${y} ${z}
```

The time in the default message is a fixed text. If you change the [expiration](expiration.md), change it here as well.

You can use color codes with `&` and all [placeholders](../placeholders.md).

Players can also see the locations of their chests with `/deathchest list`.
