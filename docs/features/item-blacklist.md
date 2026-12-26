---
description: Items which are deleted at death
---

# Item blacklist

Items on the blacklist are not put into the death chest. They are **deleted** when a player dies and also don't drop on the ground. This is useful for items which players get again after the respawn, for example a menu item or a starter kit.

If a player only has blacklisted items, no chest spawns. If `keepInventory` is enabled, the blacklist has no effect.

## Add an item

1. Open the blacklist with `/deathchest blacklist`. You need the permission `deathchest.command.blacklist`
2. Put the item into the empty slot in the bottom row
3. Click on the green block "Add item"

If the block is blue ("Force add item"), the blacklist already contains more specific items of the same type. They are replaced by the new item.

## Remove an item

Right-click the item in the blacklist.

## Which items match?

An item matches if it has the same type and all these properties of the blacklisted item: name, lore, custom model data, attribute modifiers and unbreakable. Properties which the blacklisted item doesn't have are ignored.

| Item on the blacklist | Deleted items |
| --------------------- | ------------- |
| Compass without a name | All compasses |
| Compass with the name "Menu" | Only compasses with the name "Menu" |

The items are saved in the file `plugins/DeathChest/blacklist.yml`.
