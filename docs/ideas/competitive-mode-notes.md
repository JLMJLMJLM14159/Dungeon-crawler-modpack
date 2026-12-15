# Competitive mode: decisions so far (brainstorm, not yet a design)

- `/party gamemode competitive|coop` on a normal Endless Generation party.
- Whole party starts each floor together on the same floor and races (they can meet, take loot first).
- Each player gets their own separate boss room and boss; beat it, stand on your own exit pad, that locks in your placement.
- When everyone has finished (or the 30 s after the first finish run out), money is paid out and everyone (dead players too) starts the next floor together.
- Bets come from Base Shop balances; everyone puts in the same amount. Decided: A, a bet every floor and that floor's winner takes the whole pot.
- PvP is on: racers can hurt and kill each other.
- Dying (to mobs or other players): the screen is black (no spectating, that would be cheating), then you respawn at the start of the floor after a delay (10 s), keeping your Temporary items as Temporary. No downed/revive in competitive. You only end up last if you never finish.
- Once the first player finishes, the others have 30 s (configurable) to finish; anyone not done by then is unplaced.
- My calls (not confirmed): bosses at solo strength; die in your boss room and your boss resets to full health.
- Betting details (proposed): leader sets the stake (`/party bet N`, 0 = off), taken at floor start; can't afford = races but can't win the pot; nobody finishes = refunds.
- Seeker's Circlet does nothing in competitive (too strong), and its tooltip says so.
- Decided (2026-12-15): competitive runs start on the world's Waystone checkpoint floor, like other runs. The checkpoint is one for the whole world (Endless Generation 1.20.0), so everyone starts on the same floor.
- Decided (2026-12-15): a competitive run counts as one player for difficulty (Endless Generation 1.22.0: set `Run.countAsOnePlayer`), whatever its size.
- Co-op (done in Endless Generation 1.19.0): dead members watch through a teammate's eyes, no free flying; sneak switches teammate.
