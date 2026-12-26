---
description: Supported claim and lock plugins
---

# Claim protections

A death chest only spawns if the player is allowed to build at this place. This prevents changes in the claims of other players and the player can always reach the chest. If no chest can spawn, the items drop as usual.

| Plugin | Note |
| ------ | ---- |
| [WorldGuard](https://dev.bukkit.org/projects/worldguard) | See the flag below |
| [PlotSquared](https://www.spigotmc.org/resources/plotsquared-v6.77506/) | |
| [GriefPrevention](https://www.spigotmc.org/resources/griefprevention.1884/) | |
| [RedProtect](https://www.spigotmc.org/resources/redprotect-anti-grief-server-protection-region-management-1-7-1-18.15841/) | |
| [minePlots](https://builtbybit.com/resources/mineplots.21646/) | |

The plugins are detected automatically. If several of them are installed, all of them have to allow the chest.

## WorldGuard flag

With the flag `spawn-death-chest`, you can allow death chests in certain regions:

```
/rg flag <region> spawn-death-chest allow
```

## Lock plugins

If **LWC** or **LocketteX** is installed, players can't lock death chests.
