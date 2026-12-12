# Endless Generation 1.9.0

- **Parties (co-op)**: `/party invite <player>`, `accept`, `leave`, `list`, `kick <player>` and `disband`. The
  leader starts the run and brings the whole party into one shared dungeon: same rooms, same boss, same way down.
- **Dead party members watch** in spectator mode until the others beat the boss, then come back on the next floor.
  The run ends when everyone in it is dead or has given up.
- A **Waystone** used in a party run sets the checkpoint for everyone in it; a party run starts on the leader's
  checkpoint.
- **Events for add-ons** (`com.endlessgeneration.api.DungeonRunEvent`: Entered, FloorCleared, Died, Left).

Forge 1.20.1.
