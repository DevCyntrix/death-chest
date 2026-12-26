---
description: The chest breaks while the time runs out
---

# Block break animation

The cracks on the chest show how much time is left until it [expires](expiration.md).

<figure><img src="../.gitbook/assets/breaking-chest.png" alt="A breaking death chest" width="364"><figcaption><p>The block break animation</p></figcaption></figure>

On Paper, the animation works without another plugin. On Spigot, you have to install [ProtocolLib](https://www.spigotmc.org/resources/protocollib.1997/).

```yaml
break-effect:
  enabled: true       # Set this value to false to disable the animation
  view-distance: 20.0 # Only players within this distance see the animation
```
