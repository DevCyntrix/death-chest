---
description: This feature makes the chest disappear after a certain time
---

# Expiration

By default, a death chest disappears after 10 minutes, similar to dropped items in Minecraft. If the player takes all items out, it disappears immediately.

<figure><img src="../.gitbook/assets/chest-with-hologram.png" alt="A death chest with the remaining time" width="294"><figcaption><p>Shows the time when the chest disappears</p></figcaption></figure>

```yaml
chest:
  expiration: 600 # Time in seconds. Set this value to -1 if the chests should never disappear
```

If you change the time, also change the text of the [player notification](player-notification.md). It contains "10 minutes" by default.

An admin can restore the items of an expired chest with the [chest history](chest-history.md).

## Drop the items

By default, the items are removed together with the chest. The plugin can drop them on the ground instead:

```yaml
chest:
  drop-items-after-expiration: true
```

In this case, the chest can't be restored with the chest history.

## Chests which never disappear

The chests of players with a certain permission can stay forever:

```yaml
chest:
  no-expiration-permission:
    enabled: true
    permission: 'deathchest.stays-forever'
```
