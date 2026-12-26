---
description: React to death chests or change them
---

# Events

The events are located in the package `com.github.devcyntrix.deathchest.api.event`.

## PreDeathChestSpawnEvent

It is called before the death chest of a dead player spawns. You can change the chest or cancel the event. If it is cancelled, the items drop on the ground.

| Method | Description |
| ------ | ----------- |
| `getPlayer()` | The dead player |
| `getLocation()`, `setLocation(Location)` | Location of the chest |
| `getItems()`, `setItems(ItemStack[])` | Items of the chest |
| `getCreatedAt()`, `setCreatedAt(long)` | Creation time in milliseconds |
| `getExpireAt()`, `setExpireAt(long)` | Time in milliseconds when the chest expires. `-1` means never |
| `isProtectedChest()`, `setProtectedChest(boolean)` | Protection against thieves |
| `isCancelled()`, `setCancelled(boolean)` | Prevents the chest |

## DeathChestSpawnEvent

It is called after the death chest of a dead player has spawned.

| Method | Description |
| ------ | ----------- |
| `getPlayer()` | The dead player |
| `getDeathChest()` | The new chest (`DeathChestModel`) |

## DeathChestDestroyEvent

It is called when a death chest is removed, for example because it is empty or expired.

| Method | Description |
| ------ | ----------- |
| `getDeathChest()` | The removed chest (`DeathChestModel`) |

## Example

This listener doubles the time of the chests in the nether:

```java
public class DeathChestListener implements Listener {

    @EventHandler
    public void onSpawn(PreDeathChestSpawnEvent event) {
        if (event.getExpireAt() <= 0)
            return; // The chest never expires
        if (event.getPlayer().getWorld().getEnvironment() != World.Environment.NETHER)
            return;

        long duration = event.getExpireAt() - event.getCreatedAt();
        event.setExpireAt(event.getCreatedAt() + duration * 2);
    }

}
```
