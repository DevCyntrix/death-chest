# Block break animation

The plugin has a support for block break animations. The animation looks like that:

<figure><img src="../.gitbook/assets/breaking-chest.png" alt="A breaking chest of the death chest plugin" width="364"><figcaption><p>The chest break animation</p></figcaption></figure>

If you are using Paper, the animation is already supported. If you are using Spigot, you have to install ProtocolLib to add the support for the animation.

You can disable this feature by modifying the configuration file (plugins/DeathChest/config.yml).

```yaml
break-effect:
  enabled: true # Set this value to false to disable the break animation feature.
  view-distance: 20.0 # Describes the view distance of the breaking animation
```
