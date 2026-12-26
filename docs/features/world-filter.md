---
description: Allow or disallow the death chests in certain worlds
---

# World filter

If death chests are disabled in a world, the items drop as usual.

| Filter | Death chests spawn |
| ------ | ------------------ |
| `blacklist` | In all worlds which are **not** in the list |
| `whitelist` | **Only** in the worlds in the list |

This example disables the death chests in the world `event`:

```yaml
world-filter:
  filter: blacklist
  worlds:
    - event
```

This example only enables them in the default worlds:

```yaml
world-filter:
  filter: whitelist
  worlds:
    - world
    - world_nether
    - world_the_end
```

Write the names exactly like the names of the worlds, including upper and lower case.
