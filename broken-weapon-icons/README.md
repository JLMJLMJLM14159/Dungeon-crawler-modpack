# Broken Weapon Icons

A client-only Forge 1.20.1 mod for [Lukas' Weapon Leveling](https://modrinth.com/mod/weapon-leveling).

When a weapon breaks, Weapon Leveling keeps it as a "broken item" that holds the weapon until you repair it in an
anvil. Weapons that are drawn from their own data, like Truly Modular ones, show up as a blank icon. This mod draws the
weapon the broken item holds instead, in menus, in your hand and on the ground, with a crack over the icon in menus so
you can tell it's broken.

- Client-only: servers don't need it, and you can join servers without it.
- Does nothing if Weapon Leveling isn't installed.

## Building

`./gradlew build` (Java 17). The jar is in `build/libs`.
