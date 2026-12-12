# Title-screen panorama of the mine — design

Approved by the user on 2026-12-12 ("the mine sounds good"; resource pack vs mod left to me).

## Intent
The title screen's turning background shows the inside of the dungeon's mine room instead of
Minecraft's landscapes, so the modpack feels like the dungeon crawler from the first screen.

## Goals
- Six 1024×1024 panorama pictures (`panorama_0`–`panorama_5`) taken inside the mine as players
  see it in a run: ore walls (processor list applied), beams, hanging lanterns, no mobs, no HUD.
- Camera in the middle of the room at head height, looking level.
- Vanilla's slow rotation, title logo, splash text and (with Dungeon Theme) dark buttons unchanged.

## Non-goals / anti-goals
- No code changes to any mod. Not tied to Dungeon Theme's `enabled` switch.
- Must not show void or sky through doorways, or leftover jigsaw blocks — that would look broken.

## Approaches
1. **kubejs/assets in the example dungeon's KubeJS files (picked, my call).** Six PNGs at
   `kubejs/assets/minecraft/textures/gui/title/background/`. No code, easy to swap or delete,
   ships with the dungeon it shows. Cost: Dungeon Theme's off switch doesn't bring vanilla back.
2. Ship the pictures inside Dungeon Theme. Ties it to the off switch, but makes a general menu
   theme dungeon-specific.
3. A separate resource pack. Players would have to enable it; more to explain.

## How (left to the builder)
Capture with `Minecraft.grabPanoramixScreenshot(gameDir, 1024, 1024)` called from a throwaway
KubeJS client script in the test game, inside a mine whose ores are rolled the way the processor
list rolls them, with corridors (or the dungeon's own surroundings) beyond its doorways.
Check the result on the title screen before release; released as example-dungeon 1.0.10.
The pictures are fixed: if the mine changes, they are taken again.
