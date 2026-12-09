# Endless Generation Mob Info

An add-on for **Endless Generation** (1.6.1 or newer) and **[TslatEntityStatus (TES)](https://modrinth.com/mod/tslatentitystatus)** 1.6.0 or newer, for Forge 1.20.1.

Adds a line to TES's mob display for every dungeon mob:

- `Floor 3`, in grey, on ordinary dungeon mobs
- `☠ Boss · Floor 3`, in red, on a floor's boss

It shows up both above the mob (TES's in-world bars) and in TES's info box for the mob you're looking at. Mobs that
aren't from the dungeon don't get the line.

Health comes from TES itself. By default TES only shows it above mobs that are nearby and already damaged.
To show it above every nearby mob, set `inWorldHudActivation = "NEARBY_ONLY"` in `config/tslatentitystatus-common.toml`.
The example dungeon comes with a ready-made config.

Install on both the client and the server. TES is only needed on the client.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
