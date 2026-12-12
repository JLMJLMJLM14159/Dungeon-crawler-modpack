# Endless Generation 1.10.0

- **Run start check for add-ons**: before a run starts, EG posts `DungeonRunEvent.Starting`, which an add-on can
  refuse with a message (nothing is built and nobody moves). Dungeon Skills uses it so you can't go in before picking
  a class and subclass.

Forge 1.20.1.
