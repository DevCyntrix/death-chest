---
description: Replace or hide the death message of Minecraft
---

# Change death message

You can replace the death message of Minecraft. By default, this feature is disabled.

```yaml
change-death-message:
  enabled: true
  message: |-
    &7${player_name} died at ${x} ${y} ${z} in ${world}
```

The message is only changed if a death chest can spawn. You can use color codes with `&` and [these placeholders](../placeholders.md#where-can-i-use-them).

## Hide the death message

Enable the feature and remove the message:

```yaml
change-death-message:
  enabled: true
```
