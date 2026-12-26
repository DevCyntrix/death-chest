---
description: The text above the chest
---

# Holograms

<figure><img src="../.gitbook/assets/chest-with-hologram.png" alt="A hologram above a death chest" width="441"><figcaption><p>The hologram above the death chest</p></figcaption></figure>

The hologram shows the name of the dead player and the remaining time. It works without another plugin.

```yaml
hologram:
  enabled: true     # Set this value to false to disable the hologram
  height: 1         # The height above the chest. Increase it if you add lines
  line-height: 0.25 # The distance between the lines
  lines:
    - '&7&lR.I.P'
    - '${player_name}'
    - '&3-&6-&3-&6-&3-&6-&3-'
    - '${duration}'
```

You can use color codes with `&` and all [placeholders](../placeholders.md).

If the [thief protection](chest-protection.md) expires on your server, you can show its remaining time with `${thief_duration}`.
