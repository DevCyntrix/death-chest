---
description: This feature makes the chest disappear after a certain time
---

# Expiration

If you want to stay close to the Minecraft logic, you can let the chest disappear after a certain time, like dropped items.

<figure><img src="../.gitbook/assets/chest-with-hologram.png" alt="" width="294"><figcaption><p>Shows the time when the chest disappear</p></figcaption></figure>

If you want to change the expiration time you can edit it in the configuration file (plugins/DeathChest/config.yml):

```yaml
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
```

The plugin can also drop the items when the chest disappears, and the chest can stay forever for players with a specific permission.
