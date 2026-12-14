# Quick Loot (Forge 1.20.1)

Shift + right-click a chest, barrel or any other container to move everything inside
straight into your inventory, without opening it.

- Works on chests (including double chests), trapped chests, barrels, shulker boxes,
  hoppers, droppers, dispensers, furnaces, brewing stands and modded containers.
- Unopened loot chests (dungeon chests, Endless Generation chests, ...) roll their loot
  for you first, just as if you had opened them.
- Works with [Lootr](https://modrinth.com/mod/lootr): you get your own copy of the loot, exactly
  as if you had opened the chest (Lootr's advancements, stats, decay and refresh all still apply),
  and the chest or barrel shows as opened for you straight away. Lootr minecarts are not supported.
- Other blocks that give each player their own loot (Deep Pockets' safe chest) work the same way. Mods and
  datapacks can add such blocks to the block tag `quickloot:loot_through_menu`.
- Items stack onto what you already carry first, then fill empty slots (hotbar first).
- With [Deep Pockets](../deep-pockets) installed, the loot goes into its storage instead (Temporary during a dungeon run).
- If not everything fits, the rest stays in the container and a message appears above
  the hotbar: *"Not enough space: there is still loot inside the chest"*.
- Items are never deleted, also not in creative mode.
- Locked containers (vanilla `Lock` tag) stay locked.
- Shift + right-click on anything that is not a container works as normal.

Install it on the server **and** on every client (the client part stops the chest GUI
opening and stops a block in your hand from being placed).

## Config

`saves/<world>/serverconfig/quickloot-server.toml`

| Option | Default | |
|---|---|---|
| `emptyHandOnly` | `false` | Only loot when your main hand is empty, so you can still shift-place blocks (hoppers, for example) against chests. |

## Block tag

`#quickloot:ignored`: blocks that Quick Loot leaves alone. Empty by default; add blocks
from a datapack (`data/quickloot/tags/blocks/ignored.json`).
