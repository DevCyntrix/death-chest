---
description: The inventory which opens if you right-click the death chest
---

# Inventory

<figure><img src="../.gitbook/assets/chest-inventory.png" alt="The inventory of a death chest"><figcaption><p>The inventory of the death chest</p></figcaption></figure>

The inventory contains all dropped items. If a player breaks the chest, the items drop on the ground.

```yaml
inventory:
  title: 'Death Chest'
  size: flexible
```

You can use color codes with `&` and [placeholders](../placeholders.md) in the title.

| Size | Description |
| ---- | ----------- |
| `flexible` | As many rows as necessary for the items |
| `constant` | Always 5 rows (45 slots) |
