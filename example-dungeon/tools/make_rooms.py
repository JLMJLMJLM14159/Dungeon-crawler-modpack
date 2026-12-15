"""Writes the example dungeon's room .nbt files (the same format a Structure Block saves).

Usage: python3 tools/make_rooms.py
Writes into kubejs/data/endlessgeneration/structures/rooms/.
"""
import gzip, os, struct

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'kubejs', 'data', 'endlessgeneration', 'structures', 'rooms')
DATA_VERSION = 3465  # 1.20.1

# --- minimal NBT writer -------------------------------------------------
END, BYTE, INT, FLOAT, DOUBLE, STRING, LIST, COMPOUND = 0, 1, 3, 5, 6, 8, 9, 10
class Int(int): pass
class Byte(int): pass
class Float(float): pass
class Double(float): pass

def w_str(s):
    b = s.encode()
    return struct.pack('>H', len(b)) + b

def tag_type(v):
    if isinstance(v, Byte) or isinstance(v, bool): return BYTE
    if isinstance(v, int): return INT
    if isinstance(v, Float): return FLOAT
    if isinstance(v, float): return DOUBLE
    if isinstance(v, str): return STRING
    if isinstance(v, list): return LIST
    if isinstance(v, dict): return COMPOUND
    raise TypeError(v)

def w_payload(v):
    t = tag_type(v)
    if t == BYTE: return struct.pack('>b', int(v))
    if t == INT: return struct.pack('>i', v)
    if t == FLOAT: return struct.pack('>f', v)
    if t == DOUBLE: return struct.pack('>d', v)
    if t == STRING: return w_str(v)
    if t == LIST:
        et = tag_type(v[0]) if v else END
        return struct.pack('>bi', et, len(v)) + b''.join(w_payload(x) for x in v)
    out = b''
    for k, x in v.items(): out += struct.pack('>b', tag_type(x)) + w_str(k) + w_payload(x)
    return out + b'\x00'

def write_nbt(path, root):
    with open(path, 'wb') as raw, gzip.GzipFile(fileobj=raw, mode='wb', mtime=0) as f:   # mtime=0: same room, same bytes
        f.write(struct.pack('>b', COMPOUND) + w_str('') + w_payload(root))

# --- mobs ---------------------------------------------------------------
EQ = 'exampledungeon:equipment/'

def mob(kind, chance=1.0, equipment=None, drop=0.3, min_depth=2, extra=None):
    """A mob saved in a room. These settings are read by Endless Generation when the room is built.
    min_depth=2 keeps mobs out of the rooms right next to the start room. extra = more entity NBT."""
    settings = {'chance': Float(chance), 'min_depth': Int(min_depth)}
    if equipment:
        settings['equipment'] = EQ + equipment
        settings['drop_chance'] = Float(drop)
    nbt = {'id': 'minecraft:' + kind, 'PersistenceRequired': Byte(1), 'CanPickUpLoot': Byte(0),
           'ForgeData': {'endlessgeneration': settings}}
    nbt.update(extra or {})
    return nbt

# Piglins and hoglins outside the Nether turn into zombified ones after 15 seconds unless told not to.
NO_ZOMBIFY = {'IsImmuneToZombification': Byte(1)}

# --- room builder -------------------------------------------------------
H = 7                 # default height: floor y=0, inside y=1..5, ceiling y=6
DOOR = range(6, 10)   # middle 4 blocks of a 16-wide wall
DOOR_H = range(1, 5)  # 4 tall
CHEST = 'exampledungeon:chests/'
BUILT = {}            # name -> Room, filled by save (the tests read it)

class Room:
    def __init__(self, sx, sz, h=H):
        self.sx, self.sz, self.h = sx, sz, h
        self.blocks = {}    # (x,y,z) -> (name, props, nbt)
        self.entities = []

    def set(self, x, y, z, name, props=None, nbt=None): self.blocks[(x, y, z)] = (name, props or {}, nbt)
    def clear(self, x, y, z): self.blocks.pop((x, y, z), None)

    def box(self, x0, y0, z0, x1, y1, z1, name, props=None):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.set(x, y, z, name, props)

    def shell(self, floor, wall, ceiling):
        self.box(0, 0, 0, self.sx - 1, 0, self.sz - 1, floor)
        self.box(0, self.h - 1, 0, self.sx - 1, self.h - 1, self.sz - 1, ceiling)
        for y in range(1, self.h - 1):
            for x in range(self.sx):
                self.set(x, y, 0, wall); self.set(x, y, self.sz - 1, wall)
            for z in range(self.sz):
                self.set(0, y, z, wall); self.set(self.sx - 1, y, z, wall)
        self.floor = floor

    def door(self, side, cell=0):
        """side: n/s/e/w; cell: which chunk along that wall (for rooms bigger than one chunk)."""
        o = cell * 16
        if side in 'ns':
            z = 0 if side == 'n' else self.sz - 1
            for x in DOOR:
                for y in DOOR_H: self.clear(o + x, y, z)
            jx, jz = o + 7, z
        else:
            x = 0 if side == 'w' else self.sx - 1
            for z in DOOR:
                for y in DOOR_H: self.clear(x, y, o + z)
            jx, jz = x, o + 7
        facing = {'n': 'north', 's': 'south', 'e': 'east', 'w': 'west'}[side]
        self.set(jx, 0, jz, 'minecraft:jigsaw', {'orientation': f'{facing}_up'}, {
            'id': 'minecraft:jigsaw', 'name': 'minecraft:empty', 'target': 'minecraft:empty',
            'pool': 'minecraft:empty', 'final_state': self.floor, 'joint': 'rollable',
            'placement_priority': Int(0), 'selection_priority': Int(0)})

    def lights(self, name='minecraft:glowstone'):
        # One light in the ceiling every 4 blocks, so nowhere on the floor is more than 4 blocks (sideways) from one.
        for x in range(2, self.sx - 1, 4):
            for z in range(2, self.sz - 1, 4): self.set(x, self.h - 1, z, name)

    def chest(self, x, z, table, facing='south', block='chest', y=1):
        props = {'facing': facing, 'waterlogged': 'false'}
        if block == 'chest': props['type'] = 'single'
        if block == 'barrel': props = {'facing': 'up', 'open': 'false'}
        self.set(x, y, z, 'minecraft:' + block, props, {'id': 'minecraft:' + block, 'LootTable': CHEST + table})

    def add(self, x, z, nbt, y=1):
        """Puts a mob standing on the floor at block (x, z)."""
        pos = [x + 0.5, float(y), z + 0.5]
        self.entities.append({'pos': [Double(p) for p in pos], 'blockPos': [Int(x), Int(y), Int(z)], 'nbt': nbt})

    def save(self, name):
        palette, index, blocks = [], {}, []
        for (x, y, z), (bname, props, nbt) in sorted(self.blocks.items()):
            key = (bname, tuple(sorted(props.items())))
            if key not in index:
                index[key] = len(palette)
                entry = {'Name': bname}
                if props: entry['Properties'] = dict(props)
                palette.append(entry)
            b = {'pos': [Int(x), Int(y), Int(z)], 'state': Int(index[key])}
            if nbt: b['nbt'] = nbt
            blocks.append(b)
        write_nbt(os.path.join(OUT, name + '.nbt'), {
            'DataVersion': Int(DATA_VERSION), 'size': [Int(self.sx), Int(self.h), Int(self.sz)],
            'palette': palette, 'blocks': blocks, 'entities': self.entities})
        BUILT[name] = self
        print(f'{name}: {self.sx}x{self.h}x{self.sz}, {len(blocks)} blocks, {len(self.entities)} mobs')

# --- rooms --------------------------------------------------------------
def corridor(name, doors, webs=False, kind=None):
    """kind: None (plain), 'collapsed' (rubble to climb over) or 'arrows' (tripwire arrow traps); webs=True: cobwebs."""
    r = Room(16, 16)
    r.shell('minecraft:deepslate_tiles', 'minecraft:deepslate_bricks', 'minecraft:deepslate_bricks')
    # solid everywhere except a 4-wide path from the centre to each door
    r.box(1, 1, 1, 14, 5, 14, 'minecraft:deepslate_bricks')
    path = set()
    for y in range(1, 5):
        for x in DOOR:
            for z in DOOR: r.clear(x, y, z); path.add((x, y, z))
        for side in doors:
            xs, zs = {'n': (DOOR, range(1, 10)), 's': (DOOR, range(6, 15)),
                      'w': (range(1, 10), DOOR), 'e': (range(6, 15), DOOR)}[side]
            for x in xs:
                for z in zs: r.clear(x, y, z); path.add((x, y, z))
    for side in doors: r.door(side)
    if webs:
        # cobwebs in the top corners of the path, a few low ones to slow you down
        for (x, y, z) in sorted(path):
            if y == 4 and (x in (6, 9) or z in (6, 9)) and (x + z) % 2 == 0: r.set(x, y, z, 'minecraft:cobweb')
            if y == 1 and (x * 7 + z * 3) % 11 == 0 and (x, z) != (7, 7): r.set(x, y, z, 'minecraft:cobweb')
        r.set(8, 4, 8, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
        r.add(7, 7, mob('spider', 0.8))
        r.add(8, 8, mob('cave_spider', 0.6))
        r.add(7, 8, mob('cave_spider', 0.4))
    elif kind == 'collapsed':
        # Part of the ceiling has come down: rubble a block high to climb over, never more, and a few hanging
        # blocks up top. Standing on the rubble (y=2) there's still head room (y=3 is clear).
        for (x, y, z) in sorted(path):
            k = (x * 5 + z * 7) % 9
            if y == 1 and k in (0, 4) and (x, z) != (7, 7): r.set(x, y, z, 'minecraft:cobblestone')
            elif y == 1 and k == 2: r.set(x, y, z, *SLAB('minecraft:cobblestone_slab'))
            elif y == 4 and k in (1, 5, 6): r.set(x, y, z, 'minecraft:mossy_cobblestone')
        r.set(8, 4, 8, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
        r.add(7, 7, mob('zombie', 0.4, 'miner'))
        r.add(8, 8, mob('skeleton', 0.4, 'ranged'))    # no silverfish: they'd hide in the rubble
        r.add(9, 6, mob('spider', 0.4))
    elif kind == 'arrows':
        # Two tripwires across the path. Each one fires the dispensers in the walls on both sides (16 arrows each),
        # at chest height. It hurts; it doesn't block the way.
        for z in (4, 11):
            for x, facing in ((5, 'east'), (10, 'west')):
                hook_x = 6 if x == 5 else 9
                r.set(hook_x, 1, z, 'minecraft:tripwire_hook', {'facing': facing, 'attached': 'true', 'powered': 'false'})
                r.set(x, 2, z, 'minecraft:dispenser', {'facing': facing, 'triggered': 'false'},
                      {'id': 'minecraft:dispenser', 'Items': [{'Slot': Byte(0), 'id': 'minecraft:arrow', 'Count': Byte(16)}]})
            for x in (7, 8):
                r.set(x, 1, z, 'minecraft:tripwire', {'attached': 'true', 'disarmed': 'false', 'powered': 'false',
                                                      'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false'})
        r.set(7, 5, 7, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
        r.add(8, 7, mob('skeleton', 0.4, 'ranged'))
    else:
        r.set(7, 5, 7, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
        r.add(7, 7, mob('zombie', 0.35, 'melee'))      # sometimes a lone zombie
        r.add(8, 8, mob('spider', 0.2))                # or a spider (string for bows)
        r.add(8, 7, mob('creeper', 0.08, min_depth=3))
    r.save(name)

def bars(r, x, y, z, along):
    """Iron bars that join up in a line running along 'x' or 'z'."""
    ns = 'true' if along == 'z' else 'false'; ew = 'true' if along == 'x' else 'false'
    r.set(x, y, z, 'minecraft:iron_bars', {'east': ew, 'west': ew, 'north': ns, 'south': ns, 'waterlogged': 'false'})

SLAB = lambda n: (n, {'type': 'bottom', 'waterlogged': 'false'})

def main():
    os.makedirs(OUT, exist_ok=True)
    corridor('corridor_straight', 'ns')
    corridor('corridor_corner', 'ne')
    corridor('corridor_t', 'new')
    corridor('corridor_cross', 'nesw')

    # Start: safe, with a small supply chest.
    start = Room(16, 16)
    start.shell('minecraft:polished_andesite', 'minecraft:stone_bricks', 'minecraft:stone_bricks')
    for s in 'nesw': start.door(s)
    for x, z in ((7, 7), (8, 8), (7, 8), (8, 7)): start.set(x, 0, z, 'minecraft:chiseled_stone_bricks')
    start.chest(2, 2, 'start')
    start.lights(); start.save('start_hub')

    # Hall: two chunks long, the busiest room.
    hall = Room(32, 16)
    hall.shell('minecraft:spruce_planks', 'minecraft:stone_bricks', 'minecraft:spruce_planks')
    hall.door('n', 0); hall.door('s', 1); hall.door('w'); hall.door('e')
    for x in (8, 15, 16, 23):
        for z in (4, 11): hall.box(x, 1, z, x, 5, z, 'minecraft:spruce_log', {'axis': 'y'})
    hall.chest(2, 13, 'supplies', 'north'); hall.chest(29, 2, 'supplies', 'south')
    hall.add(5, 7, mob('zombie', 0.8, 'melee'))
    hall.add(12, 9, mob('zombie', 0.6, 'melee'))
    hall.add(20, 6, mob('skeleton', 0.7, 'ranged'))
    hall.add(26, 9, mob('husk', 0.5, 'melee'))
    hall.add(10, 3, mob('spider', 0.5))
    hall.add(22, 12, mob('creeper', 0.3, min_depth=3))
    hall.lights(); hall.save('room_hall')

    # Armory: racks of junk, a chest of weapon materials, armed guards.
    arm = Room(16, 16)
    arm.shell('minecraft:polished_andesite', 'minecraft:stone_bricks',
              'minecraft:stone_bricks')
    arm.door('n'); arm.door('s'); arm.door('e')
    for z in (2, 4, 11, 13):
        arm.set(1, 1, z, 'minecraft:barrel', {'facing': 'east', 'open': 'false'})
        arm.set(1, 2, z, 'minecraft:iron_bars', {'east': 'false', 'west': 'false', 'north': 'true', 'south': 'true', 'waterlogged': 'false'})
    arm.set(1, 1, 3, 'minecraft:smithing_table'); arm.set(1, 1, 12, 'minecraft:grindstone', {'face': 'floor', 'facing': 'east'})
    arm.chest(2, 7, 'armory', 'east'); arm.chest(2, 8, 'armory', 'east')
    arm.add(8, 5, mob('zombie', 1.0, 'melee', 0.4))
    arm.add(10, 10, mob('vindicator', 0.5, 'axe', 0.4))
    arm.add(12, 4, mob('creeper', 0.25, min_depth=3))
    arm.lights(); arm.save('room_armory')

    # Mine: a narrow, low tunnel (2 wide, 3 high) between the east and west doorways, cut through locked deepslate.
    # Its walls and ceiling are one layer of stone with about 1 in 3 blocks ore (purple wool becomes ore; see
    # processor_list/rooms/room_mine.json).
    mine = Room(16, 16)
    mine.shell('minecraft:cobblestone', 'minecraft:deepslate', 'minecraft:deepslate')   # locked outer walls and ceiling
    mine.box(1, 1, 1, 14, mine.h - 2, 14, 'minecraft:deepslate')
    mine.door('e'); mine.door('w')
    for x in (1, 14):                                       # doorway-sized mouths at each end
        for y in range(1, 5):
            for z in range(6, 10): mine.clear(x, y, z)
    supports = (4, 8, 12)
    spots = []
    for x in range(2, 14):
        for y in range(1, 4):
            for z in (7, 8): mine.clear(x, y, z)            # the tunnel
            for z in (6, 9):
                mine.set(x, y, z, 'minecraft:stone'); spots.append((x, y, z))
        for z in (7, 8):
            mine.set(x, 4, z, 'minecraft:stone'); spots.append((x, 4, z))
    for x in supports:                                      # wooden supports
        for y in range(1, 4):
            for z in (6, 9): mine.set(x, y, z, 'minecraft:stripped_oak_log', {'axis': 'y'})
        for z in (7, 8): mine.set(x, 4, z, 'minecraft:oak_planks')
    mine.clear(6, 2, 9)                                     # the chest sits in a nook in the wall, with air above
    mine.chest(6, 9, 'ores', 'north')                       # so it can open
    import random
    spots = [p for p in spots if p[0] not in supports and p[:1] + p[2:] != (6, 9)]
    for x, y, z in random.Random(7).sample(spots, 21):
        mine.set(x, y, z, 'minecraft:purple_wool')   # ore you mine is Safe in a run (Deep Pockets 1.7.0)
    for x, z in ((4, 7), (8, 8), (12, 7)):                  # lanterns hang from the supports, above head height
        mine.set(x, 3, z, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    mine.add(6, 7, mob('zombie', 0.7, 'miner'))
    mine.add(11, 7, mob('skeleton', 0.5, 'ranged'))
    mine.add(3, 8, mob('spider', 0.4))
    mine.add(13, 7, mob('creeper', 0.25, min_depth=3))     # its blast only breaks the stone and ore
    mine.save('room_mine')

    # Crypt: skeletons and a bone chest.
    crypt = Room(16, 16)
    crypt.shell('minecraft:polished_deepslate', 'minecraft:deepslate_tiles', 'minecraft:deepslate_tiles')
    crypt.door('n'); crypt.door('w')
    for x in (3, 12):
        for z in (4, 11): crypt.box(x, 1, z, x + 1, 1, z, 'minecraft:polished_deepslate_slab', {'type': 'bottom', 'waterlogged': 'false'})
    crypt.chest(13, 13, 'supplies', 'north')
    crypt.add(5, 8, mob('skeleton', 0.8, 'ranged'))
    crypt.add(11, 7, mob('skeleton', 0.6, 'ranged'))
    crypt.add(8, 12, mob('zombie', 0.4, 'melee'))
    crypt.add(8, 4, mob('spider', 0.5))
    crypt.lights('minecraft:sea_lantern'); crypt.save('room_to8_crypt')   # floors 1-8 only (to8)

    # Vault: the good loot, always guarded.
    loot = Room(16, 16)
    loot.shell('minecraft:polished_blackstone_bricks', 'minecraft:polished_blackstone_bricks', 'minecraft:polished_blackstone')
    loot.door('s')
    loot.chest(7, 7, 'vault'); loot.chest(4, 4, 'ores', block='barrel'); loot.chest(11, 4, 'ores', block='barrel')
    for p in ((5, 5), (10, 5), (5, 10), (10, 10)): loot.set(p[0], 0, p[1], 'minecraft:gold_block')
    loot.add(5, 10, mob('zombie', 1.0, 'guard', 0.5))
    loot.add(10, 10, mob('vindicator', 1.0, 'guard', 0.5))
    loot.lights('minecraft:shroomlight'); loot.save('loot_vault')

    # Rest: no mobs, a barrel of food.
    rest = Room(16, 16)
    rest.shell('minecraft:moss_block', 'minecraft:mossy_stone_bricks', 'minecraft:mossy_stone_bricks')
    rest.door('n'); rest.door('s')
    rest.set(7, 1, 7, 'minecraft:campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    rest.chest(3, 3, 'rest', block='barrel')
    rest.set(9, 1, 7, 'deeppockets:strongbox')   # Deep Pockets: click it to make the party's finds safe
    rest.lights(); rest.save('rest_campfire')

    # Boss arena: big, and only 8 tall (6 blocks of air) so a wither can't fly out of reach. No mobs saved in it: Endless Generation
    # spawns the floor's boss (config bossMobs) when a player walks in. Two doorways, across from each other: you come in
    # through one, and once the boss is dead the other opens into the exit room (Endless Generation 1.11.0+).
    boss = Room(32, 32, h=8)
    boss.shell('minecraft:polished_blackstone_bricks', 'minecraft:red_nether_bricks', 'minecraft:nether_bricks')
    boss.door('s', 0); boss.door('n', 0)
    for x, z in ((6, 6), (25, 6), (6, 25), (25, 25)):
        boss.box(x, 1, z, x + 1, 6, z + 1, 'minecraft:polished_blackstone')
    boss.lights('minecraft:shroomlight')
    for x in range(2, boss.sx - 1, 4):   # invisible light blocks at head height (no collision), so the whole arena is bright
        for z in range(2, boss.sz - 1, 4):
            if (x, 3, z) not in boss.blocks:
                boss.set(x, 3, z, 'minecraft:light', {'level': '15', 'waterlogged': 'false'})
    boss.save('boss_arena')

    # Exit room: built behind the boss arena once the boss is dead. Endless Generation puts the way down (crying
    # obsidian) on the middle 2x2 (blocks 7 and 8 each way), inside the 6-wide gilded ring whichever way the room is
    # turned. The chest is the floor's boss reward, and there are crafting stations along the side walls.
    exit_room = Room(16, 16)
    exit_room.shell('minecraft:polished_blackstone_bricks', 'minecraft:red_nether_bricks', 'minecraft:nether_bricks')
    exit_room.door('s')
    for i in range(5, 11):
        for j in (5, 10):
            exit_room.set(i, 0, j, 'minecraft:gilded_blackstone'); exit_room.set(j, 0, i, 'minecraft:gilded_blackstone')
    exit_room.chest(7, 2, 'boss')
    # Crafting stations along the side walls, for after the fight: crafting, smelting, and Truly Modular's workbench
    # (without that mod its spot is just air).
    west = [('minecraft:crafting_table', {}),
            ('minecraft:furnace', {'facing': 'east', 'lit': 'false'}),
            ('minecraft:blast_furnace', {'facing': 'east', 'lit': 'false'}),
            ('minecraft:smoker', {'facing': 'east', 'lit': 'false'})]
    east = [('miapi:modular_work_bench', {'facing': 'west'}),
            ('minecraft:anvil', {'facing': 'north'}),
            ('minecraft:smithing_table', {}),
            ('minecraft:grindstone', {'face': 'floor', 'facing': 'north'})]
    for z, (name, props) in enumerate(west, start=2): exit_room.set(1, 1, z, name, props)
    for z, (name, props) in enumerate(east, start=2): exit_room.set(14, 1, z, name, props)
    exit_room.lights('minecraft:shroomlight'); exit_room.save('exit_portal')

    # ---- new rooms. A part f<N> in the name keeps a room off floors above N (Endless Generation 1.7.0+).

    # Library (every floor): shelves, lecterns, a chest of paper and books.
    lib = Room(16, 16)
    lib.shell('minecraft:dark_oak_planks', 'minecraft:stone_bricks', 'minecraft:dark_oak_planks')
    lib.door('n'); lib.door('s'); lib.door('e')
    for x in (3, 12):                      # two free-standing shelves
        lib.box(x, 1, 3, x, 3, 5, 'minecraft:bookshelf'); lib.box(x, 1, 10, x, 3, 12, 'minecraft:bookshelf')
    lib.box(1, 1, 1, 1, 4, 5, 'minecraft:bookshelf'); lib.box(1, 1, 10, 1, 4, 14, 'minecraft:bookshelf')
    for z in (7, 8): lib.set(7, 1, z, 'minecraft:lectern', {'facing': 'east', 'has_book': 'false', 'powered': 'false'})
    lib.chest(14, 2, 'library', 'west')
    lib.add(5, 8, mob('zombie', 0.6, 'melee'))
    lib.add(10, 7, mob('skeleton', 0.5, 'ranged'))
    lib.add(9, 13, mob('spider', 0.35))
    lib.lights(); lib.save('room_library')

    # Barracks (every floor): two chunks of bunks, barrels and soldiers.
    bar = Room(32, 16)
    bar.shell('minecraft:spruce_planks', 'minecraft:cobblestone', 'minecraft:spruce_planks')
    bar.door('n', 0); bar.door('s', 1); bar.door('w'); bar.door('e')
    for x in range(3, 29, 4):
        if x in (7, 23): continue
        for hz, fz, facing in ((1, 2, 'north'), (14, 13, 'south')):   # beds with their heads against the wall
            bar.set(x, 1, hz, 'minecraft:red_bed', {'facing': facing, 'part': 'head', 'occupied': 'false'})
            bar.set(x, 1, fz, 'minecraft:red_bed', {'facing': facing, 'part': 'foot', 'occupied': 'false'})
    bar.chest(30, 2, 'supplies', block='barrel'); bar.chest(1, 13, 'supplies', block='barrel'); bar.chest(16, 1, 'armory', 'south')
    bar.add(6, 8, mob('zombie', 0.8, 'melee'))
    bar.add(14, 6, mob('zombie', 0.6, 'melee'))
    bar.add(20, 9, mob('vindicator', 0.4, 'axe', 0.4))
    bar.add(26, 7, mob('skeleton', 0.6, 'ranged'))
    bar.add(17, 10, mob('creeper', 0.3, min_depth=3))
    bar.add(10, 9, mob('spider', 0.3))
    bar.lights(); bar.save('room_barracks')

    # Flooded cistern (floor 2+): a raised walkway around and across a shallow pool.
    cis = Room(16, 16)
    cis.shell('minecraft:prismarine_bricks', 'minecraft:dark_prismarine', 'minecraft:prismarine_bricks')
    for x in range(1, 15):
        for z in range(1, 15):
            walk = x in (1, 2, 13, 14) or z in (1, 2, 13, 14) or x in (7, 8) or z in (7, 8)
            if walk: cis.set(x, 1, z, *SLAB('minecraft:prismarine_brick_slab'))
            else: cis.set(x, 1, z, 'minecraft:water', {'level': '0'})
    cis.door('n'); cis.door('s'); cis.door('w')
    for x, z in ((4, 4), (11, 4), (4, 11), (11, 11)): cis.box(x, 2, z, x, 5, z, 'minecraft:prismarine_wall', {'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none', 'waterlogged': 'false'})
    cis.chest(13, 13, 'supplies', 'north')      # replaces the walkway slab under it
    cis.add(4, 7, mob('drowned', 0.8, 'melee'), y=2)
    cis.add(11, 8, mob('drowned', 0.6, 'melee'), y=2)
    cis.add(7, 12, mob('spider', 0.3), y=2)
    cis.lights('minecraft:sea_lantern'); cis.save('room_f2_cistern')

    # Spider-web corridors (floor 2+): spiders and cave spiders in the webs.
    corridor('corridor_f2_webs', 'ns', webs=True)
    corridor('corridor_f2_webs_t', 'new', webs=True)

    # Lava forge (floor 3+): blast furnaces, anvils, lava cauldrons, fire-proof guards.
    fg = Room(16, 16)
    fg.shell('minecraft:polished_blackstone', 'minecraft:blackstone', 'minecraft:polished_blackstone_bricks')
    fg.door('n'); fg.door('e'); fg.door('w')
    for x in range(2, 14, 3):
        fg.set(x, 1, 14, 'minecraft:blast_furnace', {'facing': 'north', 'lit': 'false'})
        fg.set(x + 1, 1, 14, 'minecraft:lava_cauldron')
    for x, z in ((5, 6), (10, 6), (5, 10), (10, 10)): fg.set(x, 0, z, 'minecraft:magma_block')
    fg.set(7, 1, 8, 'minecraft:anvil', {'facing': 'east'}); fg.set(8, 1, 8, 'minecraft:smithing_table')
    fg.chest(1, 3, 'armory', 'east'); fg.chest(14, 12, 'ores', block='barrel')
    fg.add(4, 8, mob('wither_skeleton', 0.6, 'melee', 0.3))
    fg.add(11, 4, mob('blaze', 0.45))
    fg.add(12, 9, mob('zombie', 0.6, 'melee'))
    fg.add(6, 3, mob('creeper', 0.3, min_depth=3))
    fg.lights('minecraft:shroomlight'); fg.save('room_f3_forge')

    # Prison cells (floor 3+): barred cells down both sides, guards in the aisle.
    pr = Room(16, 16)
    pr.shell('minecraft:stone_bricks', 'minecraft:cracked_stone_bricks', 'minecraft:stone_bricks')
    pr.door('n'); pr.door('s')
    for x in (4, 11):                      # bar walls between the aisle and the cells
        for z in range(1, 15):
            if z in (3, 7, 12): continue   # a broken-open gap into each cell
            for y in range(1, 5): bars(pr, x, y, z, 'z')
    for x0, x1 in ((1, 3), (12, 14)):
        for z in (5, 10):                  # walls between cells
            pr.box(x0, 1, z, x1, 4, z, 'minecraft:cracked_stone_bricks')
    pr.set(2, 1, 1, 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
    pr.chest(13, 7, 'supplies', 'west')
    pr.add(7, 4, mob('vindicator', 0.6, 'axe', 0.4))
    pr.add(8, 10, mob('zombie_villager', 0.6, 'melee'))
    pr.add(2, 8, mob('skeleton', 0.5, 'ranged'))
    pr.add(13, 2, mob('spider', 0.4))
    pr.lights('minecraft:sea_lantern'); pr.save('room_f3_prison')

    # Sculk hall (floor 4+): two chunks of deepslate grown over with sculk. No shriekers: no warden.
    sc = Room(32, 16)
    sc.shell('minecraft:deepslate_tiles', 'minecraft:deepslate_bricks', 'minecraft:deepslate_tiles')
    sc.door('w'); sc.door('e'); sc.door('n', 1); sc.door('s', 0)
    for x in range(1, 31):
        for z in range(1, 15):
            if (x * 5 + z * 3) % 7 < 3: sc.set(x, 0, z, 'minecraft:sculk')
    for x, z in ((6, 4), (25, 11), (15, 12)):
        sc.set(x, 1, z, 'minecraft:sculk_sensor', {'sculk_sensor_phase': 'inactive', 'power': '0', 'waterlogged': 'false'})
    for x in (8, 23):
        for z in (4, 11): sc.box(x, 1, z, x, 5, z, 'minecraft:deepslate_tile_wall', {'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none', 'waterlogged': 'false'})
    for x, z in ((3, 3), (28, 12), (16, 3)): sc.set(x, 1, z, 'minecraft:candle', {'candles': '3', 'lit': 'true', 'waterlogged': 'false'})
    sc.chest(29, 2, 'armory', 'south'); sc.chest(2, 13, 'supplies', 'north')
    sc.add(5, 8, mob('zombie', 0.8, 'melee'))
    sc.add(12, 6, mob('stray', 0.7, 'ranged'))
    sc.add(19, 9, mob('wither_skeleton', 0.5, 'melee', 0.3))
    sc.add(26, 6, mob('creeper', 0.4, min_depth=3))
    sc.add(22, 12, mob('cave_spider', 0.5))
    sc.add(14, 9, mob('spider', 0.4))
    sc.lights('minecraft:ochre_froglight'); sc.save('room_f4_sculk')

    # Obsidian vault (floor 4+): the best loot, behind obsidian, with tougher guards.
    ov = Room(16, 16)
    ov.shell('minecraft:obsidian', 'minecraft:obsidian', 'minecraft:crying_obsidian')
    ov.door('s')
    ov.chest(6, 4, 'vault'); ov.chest(9, 4, 'vault'); ov.chest(2, 2, 'ores', block='barrel'); ov.chest(13, 2, 'ores', block='barrel')
    for x in range(5, 11): ov.set(x, 0, 7, 'minecraft:gold_block')
    ov.add(5, 10, mob('wither_skeleton', 1.0, 'guard', 0.5))
    ov.add(10, 10, mob('vindicator', 1.0, 'guard', 0.5))
    ov.add(8, 6, mob('evoker', 0.4))
    ov.lights('minecraft:shroomlight'); ov.save('loot_f4_obsidian')

    # Challenge room (every floor, as rare as a vault: the loot_ type): step on the pressure plate in the middle to
    # start three waves of mobs (Endless Generation 1.16.0+). Beat them and the lodestone turns into the reward chest (a Deep Pockets safe chest: Safe loot, a copy each).
    ch = Room(16, 16)
    ch.shell('minecraft:polished_blackstone', 'minecraft:polished_blackstone_bricks', 'minecraft:polished_blackstone_bricks')
    ch.door('n')
    for i in range(3, 13):
        for j in (3, 12): ch.set(i, 0, j, 'minecraft:chiseled_polished_blackstone'); ch.set(j, 0, i, 'minecraft:chiseled_polished_blackstone')
    ch.set(7, 1, 7, 'minecraft:polished_blackstone_pressure_plate', {'powered': 'false'})
    ch.set(7, 1, 14, 'minecraft:lodestone')
    ch.lights(); ch.save('loot_challenge')

    # Nether fortress (floor 3+, as rare as a vault): a blaze spawner on a platform in a fenced lava moat. Breaking the
    # spawner stops it (Locked Blocks: spawners are breakable).
    ne = Room(32, 32, h=9)
    ne.shell('minecraft:nether_bricks', 'minecraft:nether_bricks', 'minecraft:nether_bricks')
    for x in range(1, 31):
        for z in range(1, 31):
            k = (x * 7 + z * 13) % 17
            if k < 3: ne.set(x, 0, z, 'minecraft:netherrack')
            elif k == 3: ne.set(x, 0, z, 'minecraft:magma_block')
    for x, z in ((3, 3), (28, 3), (3, 28), (28, 28)):        # soul fire in the corners
        ne.box(x - 1, 0, z - 1, x + 1, 0, z + 1, 'minecraft:soul_sand')
        ne.set(x, 1, z, 'minecraft:soul_fire')
    fence = lambda: ('minecraft:nether_brick_fence', {'east': 'false', 'west': 'false', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
    for x in range(8, 24):
        for z in range(8, 24):
            edge = x in (8, 23) or z in (8, 23)
            inner = 11 <= x <= 20 and 11 <= z <= 20
            if edge:                                          # curb with a fence on it
                ne.set(x, 1, z, 'minecraft:nether_bricks'); ne.set(x, 2, z, *fence())
            elif inner:                                       # the raised platform
                ne.box(x, 1, z, x, 2, z, 'minecraft:nether_bricks')
                if x in (11, 20) or z in (11, 20): ne.set(x, 3, z, *fence())
            else: ne.set(x, 1, z, 'minecraft:lava', {'level': '0'})
    for x in range(14, 18):                                   # the bridge, from the north
        ne.clear(x, 2, 8)
        ne.set(x, 1, 7, 'minecraft:nether_brick_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
        ne.set(x, 2, 8, 'minecraft:nether_brick_stairs', {'facing': 'south', 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
        for z in (9, 10): ne.box(x, 1, z, x, 2, z, 'minecraft:nether_bricks')
        ne.clear(x, 3, 11)
    for z in (9, 10):
        for x in (14, 17): ne.set(x, 3, z, *fence())
    ne.set(15, 3, 15, 'minecraft:spawner', None, {'id': 'minecraft:mob_spawner', 'SpawnData': {'entity': {'id': 'minecraft:blaze'}}})
    ne.door('n', 0); ne.door('e', 1)
    ne.lights()
    for (x, y, z), (n, _, _) in list(ne.blocks.items()):
        if y == ne.h - 1 and n == 'minecraft:glowstone' and (x + z) % 8 == 0: ne.set(x, y, z, 'minecraft:shroomlight')
    ne.chest(28, 16, 'nether', 'west')
    ne.add(4, 8, mob('wither_skeleton', 1.0, 'melee', 0.3))
    ne.add(27, 22, mob('wither_skeleton', 0.8, 'melee', 0.3))
    ne.add(6, 25, mob('wither_skeleton', 0.6, 'melee', 0.3))
    ne.add(25, 5, mob('magma_cube', 0.6))
    ne.add(16, 27, mob('magma_cube', 0.6))
    ne.add(4, 16, mob('zombified_piglin', 0.3))
    ne.save('loot_f3_nether')

    early_rooms(); mid_rooms(); late_rooms()

def pillar(name):
    """A wall block (stone brick wall etc.) standing on its own, as a thin pillar."""
    return (name, {'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none', 'waterlogged': 'false'})

AXIS_Y = {'axis': 'y'}

def early_rooms():
    """Floor 1+: five more rooms for the first floors (the storeroom fades out after floor 8)."""
    # Flooded storeroom (floors 1-8): rows of barrels standing in water, a slab walkway down the middle and round the ends.
    st = Room(16, 16)
    st.shell('minecraft:stone_bricks', 'minecraft:mossy_stone_bricks', 'minecraft:spruce_planks')
    st.door('n'); st.door('s')
    for x in range(1, 15):
        for z in range(1, 15):
            if 6 <= x <= 9 or z in (1, 2, 13, 14): st.set(x, 1, z, *SLAB('minecraft:spruce_slab'))
            elif x in (1, 4, 11, 14): st.box(x, 1, z, x, 3 if z % 3 == 0 else 2, z, 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
            else: st.set(x, 1, z, 'minecraft:water', {'level': '0'})
    st.chest(4, 6, 'supplies', block='barrel'); st.chest(11, 9, 'supplies', block='barrel')
    st.chest(14, 14, 'supplies', 'north')
    st.add(2, 7, mob('drowned', 0.7, 'melee'))
    st.add(13, 10, mob('drowned', 0.5, 'melee'))
    st.add(7, 9, mob('zombie', 0.5, 'melee'), y=2)
    st.add(8, 13, mob('spider', 0.3), y=2)
    st.lights(); st.save('room_to8_storeroom')

    corridor('corridor_collapsed', 'nsw', kind='collapsed')
    corridor('corridor_arrow_trap', 'ns', kind='arrows')

    # Shrine: a quartz dais with candles and an offering chest, quartz pillars, a witch who looks after it.
    sh = Room(16, 16)
    sh.shell('minecraft:smooth_quartz', 'minecraft:quartz_bricks', 'minecraft:smooth_quartz')
    sh.door('w'); sh.door('e')
    sh.box(6, 1, 6, 9, 1, 9, 'minecraft:quartz_bricks')
    for x, z in ((6, 6), (9, 6), (6, 9), (9, 9)):
        sh.set(x, 2, z, 'minecraft:white_candle', {'candles': '4', 'lit': 'true', 'waterlogged': 'false'})
    sh.chest(7, 7, 'library', 'south', y=2)
    for x, z in ((3, 3), (12, 3), (3, 12), (12, 12)): sh.box(x, 1, z, x, 5, z, 'minecraft:quartz_pillar', AXIS_Y)
    sh.set(8, 2, 8, 'minecraft:brewing_stand', {'has_bottle_0': 'false', 'has_bottle_1': 'false', 'has_bottle_2': 'false'})
    sh.add(4, 8, mob('witch', 0.5))
    sh.add(11, 7, mob('skeleton', 0.6, 'ranged'))
    sh.add(8, 12, mob('zombie', 0.4, 'melee'))
    sh.lights('minecraft:sea_lantern'); sh.save('room_shrine')

    # Kitchen: smokers, a furnace, a lit campfire and a cauldron along the west wall, a long table, food barrels.
    ki = Room(16, 16)
    ki.shell('minecraft:spruce_planks', 'minecraft:bricks', 'minecraft:dark_oak_planks')
    ki.door('n'); ki.door('s'); ki.door('e')
    ki.set(1, 1, 2, 'minecraft:smoker', {'facing': 'east', 'lit': 'false'})
    ki.set(1, 1, 3, 'minecraft:smoker', {'facing': 'east', 'lit': 'false'})
    ki.chest(1, 5, 'rest', block='barrel')
    ki.set(1, 1, 7, 'minecraft:water_cauldron', {'level': '3'})
    ki.set(1, 1, 9, 'minecraft:furnace', {'facing': 'east', 'lit': 'false'})
    ki.chest(1, 11, 'rest', block='barrel')
    ki.set(1, 1, 13, 'minecraft:campfire', {'facing': 'east', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    ki.box(4, 1, 7, 11, 1, 8, 'minecraft:spruce_slab', {'type': 'top', 'waterlogged': 'false'})
    ki.chest(14, 2, 'supplies', 'west')
    ki.add(10, 4, mob('zombie_villager', 0.7, 'melee'))
    ki.add(4, 11, mob('husk', 0.5, 'melee'))
    ki.add(11, 12, mob('zombie', 0.4, 'melee'))
    ki.lights(); ki.save('room_kitchen')


def mid_rooms():
    """Floors 5-6: three rooms with their own hazards."""
    # Mushroom cave (floor 5+): mycelium, giant mushrooms, witches and spiders. 2 chunks, 9 tall.
    mu = Room(32, 16, h=9)
    mu.shell('minecraft:mycelium', 'minecraft:tuff', 'minecraft:tuff')
    mu.door('w'); mu.door('e'); mu.door('n', 1); mu.door('s', 0)
    for x in range(1, 31):
        for z in range(1, 15):
            k = (x * 11 + z * 5) % 13
            if k == 0: mu.set(x, 1, z, 'minecraft:red_mushroom')
            elif k == 6: mu.set(x, 1, z, 'minecraft:brown_mushroom')
            elif k == 3: mu.set(x, 0, z, 'minecraft:moss_block')
    for (x, z, cap) in ((5, 11, 'red'), (16, 4, 'brown'), (27, 11, 'red')):
        mu.box(x, 1, z, x, 5, z, 'minecraft:mushroom_stem')
        if cap == 'red':
            mu.box(x - 2, 6, z - 2, x + 2, 6, z + 2, 'minecraft:red_mushroom_block')
            mu.box(x - 1, 7, z - 1, x + 1, 7, z + 1, 'minecraft:red_mushroom_block')
        else:
            mu.box(x - 3, 6, z - 3, x + 3, 6, z + 3, 'minecraft:brown_mushroom_block')
    mu.chest(29, 2, 'supplies', 'south'); mu.chest(2, 13, 'ores', block='barrel')
    mu.add(8, 7, mob('witch', 0.6))
    mu.add(21, 8, mob('witch', 0.4))
    mu.add(12, 10, mob('spider', 0.6))
    mu.add(24, 4, mob('cave_spider', 0.6))
    mu.add(14, 12, mob('cave_spider', 0.5))
    mu.add(19, 11, mob('zombie', 0.6, 'melee'))
    mu.add(27, 6, mob('creeper', 0.4, min_depth=3))
    mu.lights('minecraft:shroomlight'); mu.save('room_f5_mushroom_cave')

    # Ice crypt (floor 5+): packed ice, blue-ice coffins, strays, and powder snow you sink into (and freeze in).
    ic = Room(16, 16)
    ic.shell('minecraft:packed_ice', 'minecraft:packed_ice', 'minecraft:blue_ice')
    ic.door('n'); ic.door('e')
    for x in (3, 11):
        for z in (4, 11): ic.box(x, 1, z, x + 1, 1, z, 'minecraft:blue_ice')
    for x, z in ((7, 5), (8, 11), (4, 8), (12, 7), (11, 13)): ic.set(x, 1, z, 'minecraft:powder_snow')
    ic.chest(13, 13, 'supplies', 'north'); ic.chest(2, 13, 'armory', 'north')
    ic.add(5, 7, mob('stray', 0.8, 'ranged'))
    ic.add(10, 6, mob('stray', 0.7, 'ranged'))
    ic.add(7, 12, mob('stray', 0.5, 'ranged'))
    ic.add(9, 9, mob('zombie', 0.4, 'melee'))
    ic.lights('minecraft:sea_lantern'); ic.save('room_f5_ice_crypt')

    # Lava bridge (floor 6+): blackstone bridges a block high over a lava floor (one block deep: falling in burns, but
    # you can climb back out). Walking on the bridge you're above the lava's surface, even at the edge. Blazes over it.
    lb = Room(32, 16)
    lb.shell('minecraft:blackstone', 'minecraft:polished_basalt', 'minecraft:blackstone')
    lb.door('w'); lb.door('e'); lb.door('n', 1)
    for x in range(1, 31):
        for z in range(1, 15):
            bridge = 6 <= z <= 9 or (22 <= x <= 25 and z <= 9) or (3 <= x <= 6 and z >= 11) or (4 <= x <= 5 and z == 10)
            if bridge: lb.set(x, 1, z, 'minecraft:polished_blackstone_bricks')
            else: lb.set(x, 1, z, 'minecraft:lava', {'level': '0'})
    lb.chest(4, 13, 'armory', 'north', y=2); lb.chest(5, 13, 'ores', block='barrel', y=2)
    lb.add(12, 3, mob('blaze', 0.5), y=2)
    lb.add(18, 12, mob('blaze', 0.4), y=3)
    lb.add(16, 7, mob('magma_cube', 0.6), y=2)
    lb.add(28, 8, mob('wither_skeleton', 0.6, 'melee', 0.3), y=2)
    lb.add(23, 3, mob('wither_skeleton', 0.4, 'melee', 0.3), y=2)
    lb.lights('minecraft:shroomlight'); lb.save('room_f6_lava_bridge')


def late_rooms():
    """Floor 7+ and 10+: rooms with mobs you don't meet higher up."""
    # Bastion hall (floor 7+): blackstone and gold, basalt pillars, piglin brutes and a hoglin. 2 chunks, 9 tall.
    ba = Room(32, 16, h=9)
    ba.shell('minecraft:polished_blackstone_bricks', 'minecraft:blackstone', 'minecraft:polished_blackstone_bricks')
    ba.door('w'); ba.door('e'); ba.door('s', 1)
    for x in range(1, 31):
        for z in range(1, 15):
            if (x + z) % 6 == 0: ba.set(x, 0, z, 'minecraft:gilded_blackstone')
    for x in (8, 23):
        for z in (4, 11): ba.box(x, 1, z, x, 7, z, 'minecraft:polished_basalt', AXIS_Y)
    for x in (12, 19):
        ba.set(x, 7, 7, 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
        ba.set(x, 6, 7, 'minecraft:soul_lantern', {'hanging': 'true', 'waterlogged': 'false'})
    ba.box(13, 1, 1, 18, 1, 3, 'minecraft:polished_blackstone_bricks')     # a dais against the north wall
    for x in (13, 18): ba.set(x, 0, 4, 'minecraft:gold_block')
    ba.chest(15, 2, 'nether', 'south', y=2); ba.chest(16, 2, 'armory', 'south', y=2)
    ba.add(10, 8, mob('piglin_brute', 1.0, 'axe', 0.3, extra=NO_ZOMBIFY))
    ba.add(21, 8, mob('piglin_brute', 0.7, 'axe', 0.3, extra=NO_ZOMBIFY))
    ba.add(5, 11, mob('piglin', 0.8, 'melee', extra=NO_ZOMBIFY))
    ba.add(26, 4, mob('piglin', 0.8, 'melee', extra=NO_ZOMBIFY))
    ba.add(16, 11, mob('piglin', 0.6, 'melee', extra=NO_ZOMBIFY))   # no wither skeletons or hoglins: piglins fight them
    ba.lights('minecraft:shroomlight'); ba.save('room_f7_bastion')

    # Deep-dark archive (floor 7+): rows of bookshelves on sculk-grown deepslate, illagers who read them. 2 chunks.
    ar = Room(32, 16, h=9)
    ar.shell('minecraft:deepslate_tiles', 'minecraft:deepslate_bricks', 'minecraft:deepslate_tiles')
    ar.door('w'); ar.door('e'); ar.door('n', 0)
    for x in range(1, 31):
        for z in range(1, 15):
            if (x * 3 + z * 5) % 7 < 2: ar.set(x, 0, z, 'minecraft:sculk')
    for x in (4, 11, 19, 26):
        ar.box(x, 1, 2, x, 5, 5, 'minecraft:bookshelf')
        ar.box(x, 1, 10, x, 5, 13, 'minecraft:bookshelf')
    ar.set(15, 1, 3, 'minecraft:lectern', {'facing': 'south', 'has_book': 'false', 'powered': 'false'})
    ar.set(16, 1, 12, 'minecraft:lectern', {'facing': 'north', 'has_book': 'false', 'powered': 'false'})
    for x, z in ((8, 3), (23, 12)):
        ar.set(x, 1, z, 'minecraft:sculk_sensor', {'sculk_sensor_phase': 'inactive', 'power': '0', 'waterlogged': 'false'})
    ar.chest(2, 2, 'library', 'south'); ar.chest(29, 13, 'library', 'north'); ar.chest(22, 2, 'vault', 'south')
    ar.add(8, 8, mob('vindicator', 0.8, 'axe', 0.4))
    ar.add(23, 7, mob('vindicator', 0.6, 'axe', 0.4))
    ar.add(15, 8, mob('evoker', 0.5))
    ar.add(28, 8, mob('illusioner', 0.6, 'ranged'))
    ar.lights('minecraft:verdant_froglight'); ar.save('room_f7_archive')

    # End-stone ruin (floor 10+): purpur pillars, broken end-stone walls, endermen and shulkers. 2x2 chunks, 9 tall.
    er = Room(32, 32, h=9)
    er.shell('minecraft:end_stone_bricks', 'minecraft:end_stone_bricks', 'minecraft:purpur_block')
    er.door('n', 0); er.door('s', 1); er.door('w', 1); er.door('e', 0)
    for x in range(1, 31):
        for z in range(1, 31):
            if (x * 7 + z * 3) % 5 == 0: er.set(x, 0, z, 'minecraft:end_stone')
    for x, z in ((8, 8), (23, 8), (8, 23), (23, 23)): er.box(x, 1, z, x, 7, z, 'minecraft:purpur_pillar', AXIS_Y)
    for (x0, z0, x1, z1) in ((3, 13, 6, 13), (25, 18, 28, 18), (13, 3, 13, 5), (18, 26, 18, 28)):   # broken walls
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                er.box(x, 1, z, x, 1 + (x + z) % 3, z, *pillar('minecraft:end_stone_brick_wall'))
    er.box(14, 1, 14, 17, 1, 17, 'minecraft:obsidian')                    # the middle platform
    for x, z in ((14, 14), (17, 14), (14, 17), (17, 17)): er.set(x, 2, z, 'minecraft:end_rod', {'facing': 'up'})
    er.chest(15, 15, 'vault', 'south', y=2)
    er.chest(2, 2, 'ores', block='barrel'); er.chest(29, 29, 'ores', block='barrel'); er.chest(29, 2, 'supplies', 'south')
    er.add(5, 20, mob('enderman', 0.9))
    er.add(26, 10, mob('enderman', 0.7))
    shulker = lambda c: mob('shulker', c, extra={'AttachFace': Byte(0), 'Color': Byte(10)})
    er.add(11, 11, shulker(0.8))
    er.add(20, 20, shulker(0.6))
    er.add(10, 27, mob('endermite', 0.5))
    er.add(27, 26, mob('endermite', 0.5))
    er.lights('minecraft:pearlescent_froglight'); er.save('room_f10_end_ruin')

    # Treasury (floor 10+, as rare as a vault): the best chest in the dungeon (chests/treasury), heavily guarded.
    tr = Room(16, 16)
    tr.shell('minecraft:polished_blackstone_bricks', 'minecraft:gilded_blackstone', 'minecraft:polished_blackstone')
    tr.door('s')
    for x in range(3, 13):
        for z in (3, 12): tr.set(x, 0, z, 'minecraft:gold_block'); tr.set(z, 0, x, 'minecraft:gold_block')
    tr.set(7, 0, 3, 'minecraft:diamond_block'); tr.set(8, 0, 3, 'minecraft:diamond_block')
    tr.chest(7, 3, 'treasury'); tr.chest(4, 2, 'ores', block='barrel'); tr.chest(11, 2, 'ores', block='barrel')
    tr.add(5, 10, mob('piglin_brute', 1.0, 'guard', 0.5, extra=NO_ZOMBIFY))
    tr.add(10, 10, mob('vindicator', 1.0, 'guard', 0.5))             # not a wither skeleton: the brute would attack it
    tr.add(8, 7, mob('vindicator', 1.0, 'guard', 0.5))
    tr.add(8, 5, mob('evoker', 0.6))
    tr.lights('minecraft:shroomlight'); tr.save('loot_f10_treasury')


if __name__ == '__main__':
    main()
