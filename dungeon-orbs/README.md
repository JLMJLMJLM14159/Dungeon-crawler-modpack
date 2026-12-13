# Dungeon Orbs (Forge 1.20.1)

Mobs you kill in the dungeon sometimes drop a glowing orb. It floats to you like an XP orb and helps straight away:

| Orb | Colour | Chance per kill | What it does |
|---|---|---|---|
| Health | red | 8% | Heals 3 hearts |
| Mana | blue | 6% | Gives back 40 mana (needs [Mana Bar](../mana-bar); without it there are no mana orbs) |
| Buff | gold | 3% | Strength I or Speed I for 20 seconds |

- Only mobs **you** kill (or your arrows, spells, ...) drop orbs, and at most one each.
- Only in the dungeon dimension (`endlessgeneration:dungeon`), so farms at home don't make them.
- Mobs from **spawners** never drop orbs, and neither do Endless Generation challenge-wave mobs.
- An orb nobody picks up vanishes after 30 seconds.

Everything above can be changed in `config/dungeonorbs-common.toml`: `healthChance`, `manaChance`, `buffChance`,
`healAmount`, `manaAmount`, `buffSeconds`, `lifetimeSeconds` and `dimensions`.

Install it on the server **and** on every client.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`. Tests: `./gradlew test`.
