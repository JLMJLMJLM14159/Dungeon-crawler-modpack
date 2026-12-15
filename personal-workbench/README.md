# Personal Workbench (Forge 1.20.1)

Truly Modular's workbench gets one item slot per player. Each player who opens a table works on their own item, and
it comes back to them when they close the menu, like a crafting table. Several players can use the same table at once.

- Out of the box, Truly Modular keeps the item being worked on in the table itself, so everyone who opens that table
  shares one slot: a second player gets the first player's item, and breaking the table while it's in use can
  duplicate the item. With this mod the table never stores anyone's item.
- The item no longer sits on top of the table while you work (that was the shared copy).
- An item still stored in a table from before this mod goes to the next player who opens it.
- Closing the menu, walking away, the table breaking, dying or logging out gives the item back.
- Works with Workbench Steps.

Needs Truly Modular (Modular Item API 1.1.49+); without it this mod does nothing. Install on server and client.

## Building

```bash
./gradlew build
```

The jar is `build/libs/personalworkbench-1.20.1-1.0.0.jar`.
