---
description: Use Death Chest in your own plugin
---

# Get started

## Add the dependency

Download the jar file from the [releases](https://github.com/DevCyntrix/death-chest/releases/latest), put it into the folder `libs` of your project and add it as a dependency. Do not include it in your own jar file.

### Gradle Kotlin

```kotlin
dependencies {
    compileOnly(files("libs/deathchest.jar"))
}
```

### Gradle Groovy

```groovy
dependencies {
    compileOnly files("libs/deathchest.jar")
}
```

### Maven

Install the file into your local repository:

```bash
mvn install:install-file -Dfile=libs/deathchest.jar -DgroupId=com.github.DevCyntrix -DartifactId=death-chest -Dversion=3.1.0 -Dpackaging=jar
```

```xml
<dependency>
    <groupId>com.github.DevCyntrix</groupId>
    <artifactId>death-chest</artifactId>
    <version>3.1.0</version>
    <scope>provided</scope>
</dependency>
```

## Change the plugin.yml

Death Chest has to be loaded before your plugin:

```yaml
depend:
  - DeathChest
```

Use `softdepend` instead if your plugin also works without Death Chest.

## Use the service

```java
import com.github.devcyntrix.deathchest.api.DeathChestService;
import com.github.devcyntrix.deathchest.feature.chest.DeathChestModel;

public class TestPlugin extends JavaPlugin {

    public void createChest(Player player, Location location, ItemStack... items) {
        DeathChestService service = getServer().getServicesManager().load(DeathChestService.class);
        if (service == null)
            return; // Death Chest is not enabled

        DeathChestModel chest = service.createDeathChest(location, player, items);
    }

}
```

Load the service every time you need it instead of saving it in a field.

| Method | Description |
| ------ | ----------- |
| `createDeathChest(location, items)` | Creates a chest without an owner which never expires |
| `createDeathChest(location, player, items)` | Creates a chest of a player which never expires |
| `createDeathChest(location, expireAt, player, items)` | Creates a chest which expires at a certain time (in milliseconds) |
| `getChests()`, `getChests(world)` | All loaded death chests |
| `getLastChest(player)` | The last death chest of a player or `null` |
| `canPlaceChestAt(location)` | Checks if a chest can be placed at a location |

You can also react to death chests with the [events](events.md).
