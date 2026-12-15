# Party-size difficulty — design

Approved by the user on 2026-12-15 ("Build it"), from the table proposed in chat.

**Why:** difficulty ignores party size, and solo is still too hard. Solo becomes easier; each extra player adds to it.

**Rules (Endless Generation, all in the common config):**
- players = run members (downed/dead included); a run flagged "count as one player" (for competitive mode, later) is 1.
- Mob and boss health × (soloHealth 0.75 + healthPerExtraPlayer 0.35 × (players − 1)).
- Damage they deal (melee, arrows, anything they cause) × (soloDamage 0.75 + damagePerExtraPlayer 0.10 × (players − 1)).
- A room mob's spawn chance below 1 × (1 + mobChancePerExtraPlayer 0.25 × (players − 1)), capped at 1. Always-there mobs unchanged.
- On top of the floor scaling and the boss scaling; floor 1 included. Challenge waves too.
- Decided when the mob is made; changes in party size only affect mobs made later.

**Approaches:** an extra multiplier at mob creation (picked: small, works with the existing floor scaling); changing the per-floor numbers per party (couples two ideas, harder to tune); spawning extra mobs per player (more work, crowds small rooms).

**Left to the builder:** names, where the multipliers are applied.
