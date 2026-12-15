# Endless Generation 1.21.0

- **Rooms can stop appearing after a floor.** Put `to` and a floor number in a room's file name: `room_to8_crypt.nbt` turns up on floors 1 to 8 only, `room_f3_to9_cells.nbt` on floors 3 to 9. Works with the existing `f<N>` first-floor tag. Older versions ignore `to<N>` (the room appears on every floor).

No new world needed: update the mod on the server and every player.

Forge 1.20.1.
