# Holograms

<figure><img src="../.gitbook/assets/chest-with-hologram.png" alt="" width="441"><figcaption><p>Depicts the holograms above the death chest</p></figcaption></figure>

The plugin supports a hologram to display the name of the dead player and the expiration time. You can configure the following properties in the configuration file (plugins/DeathChest/config.yml):

```yaml
hologram:
  enabled: true # Set this value to false to disable the hologram
  height: 1     # Set the height of the hologram above the chest
  line-height: 0.25 # Set the distance between the lines
  # Support for ${player_name}: Name
  #             ${player_displayname}: Displayname
  #             ${duration}: Time left
  #             ${thief_duration}: Time left until the thief protection expires
  lines:
    - '&7&lR.I.P'
    - '${player_name}'
    - '&3-&6-&3-&6-&3-&6-&3-'
    - '${duration}'
```
