![Death Chest](images/deathchest.png)

# Death Chest

[![Discord](https://img.shields.io/discord/899027136046841958?label=Discord)](https://discord.gg/xV4fswZrEa)
[![Documentation](https://img.shields.io/badge/Documentation-green?label=Click%20to%20read)](https://cyntrixalgorithm.gitbook.io/deathchest)
[![Release](https://img.shields.io/github/v/release/DevCyntrix/death-chest?label=Release)](https://github.com/DevCyntrix/death-chest/releases/latest)

A Minecraft plugin which puts the items of a dead player into a chest, so nobody loses them.

## Features

* **Death chest** with a hologram, a countdown, particles and a block break animation
* **Chest history** to restore chests which expired or got lost, for example after a server crash
* **Protection** against thieves and explosions
* **Claim support** for WorldGuard, PlotSquared, GriefPrevention, RedProtect and minePlots
* **Notifications** for the player or the whole server and a customizable death message
* **PlaceholderAPI** support, world filter and item blacklist

## Quick start

1. Download the plugin from [Hangar](https://hangar.papermc.io/CyntrixAlgorithm/DeathChest), [SpigotMC](https://www.spigotmc.org/resources/death-chest.101066/) or [GitHub](https://github.com/DevCyntrix/death-chest/releases/latest)
2. Move the jar file to the `plugins` folder of your server
3. Restart the server

You need Minecraft 1.20 or newer and Java 17 or newer. Folia is not supported.

## Documentation

| Page | Content |
| ---- | ------- |
| [Installation](docs/installation.md) | Requirements, installation and updates |
| [Configuration](docs/configuration.md) | All options of the config.yml |
| [Commands](docs/commands.md) and [permissions](docs/permissions.md) | What players and admins can do |
| [All features](docs/documentation.md) | Overview of all pages |
| [FAQ](docs/faq.md) | Help with common problems |
| [API](docs/api/get-started.md) | Use Death Chest in your own plugin |

You can also read the documentation on [GitBook](https://cyntrixalgorithm.gitbook.io/deathchest).

## Support

Please report bugs and ideas as an [issue](https://github.com/DevCyntrix/death-chest/issues). If you need help, join the [Discord server](https://discord.gg/xV4fswZrEa).

## Build

```bash
./gradlew build
```

You need a JDK 21. The jar file is located at `build/libs/deathchest.jar`. The changes of all versions are listed in the [changelog](CHANGELOG).

## License

Death Chest is available under the [MIT License](LICENSE).
