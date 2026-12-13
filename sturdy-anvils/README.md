# Sturdy Anvils (Forge 1.20.1)

Anvils never wear out. In vanilla, every use of an anvil (repairing, combining, renaming) has a 12% chance to turn it chipped, then damaged, then destroy it. With this mod that chance is 0.

- No config.
- Needed on the server **and** every client (it adds an item).
- Anvils that are already chipped or damaged stay that way; they just don't get worse.
- An anvil that falls and lands can still get chipped, as in vanilla. That's separate from using one.

## Everlasting Seal

Craft it from a **nether star** and a **gold ingot** (shapeless). Put gear in the left slot of an anvil and the seal in
the right slot: the gear comes out **unbreakable** at full durability, for 1 level. It works on anything that wears
out: weapons, tools, armour, bows, shields and Truly Modular items. Items that don't wear out (sticks, rings, ...) and
items that are already unbreakable get no output.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
