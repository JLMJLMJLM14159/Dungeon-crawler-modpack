"""Writes the example dungeon's room .nbt files (the same format a Structure Block saves).

Usage: python3 tools/make_rooms.py
Writes into datapack/data/endlessgeneration/structures/rooms/.
"""
import gzip, os, struct

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'datapack', 'data', 'endlessgeneration', 'structures', 'rooms')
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
    with gzip.open(path, 'wb') as f:
        f.write(struct.pack('>b', COMPOUND) + w_str('') + w_payload(root))

# --- mobs ---------------------------------------------------------------
EQ = 'exampledungeon:equipment/'

def mob(kind, chance=1.0, equipment=None, drop=0.3, min_depth=2):
    """A mob saved in a room. These settings are read by Endless Generation when the room is built.
    min_depth=2 keeps mobs out of the rooms right next to the start room."""
    settings = {'chance': Float(chance), 'min_depth': Int(min_depth)}
    if equipment:
        settings['equipment'] = EQ + equipment
        settings['drop_chance'] = Float(drop)
    return {'id': 'minecraft:' + kind, 'PersistenceRequired': Byte(1), 'CanPickUpLoot': Byte(0),
            'ForgeData': {'endlessgeneration': settings}}

# --- room builder -------------------------------------------------------
H = 7                 # default height: floor y=0, inside y=1..5, ceiling y=6
DOOR = range(6, 10)   # middle 4 blocks of a 16-wide wall
DOOR_H = range(1, 5)  # 4 tall
CHEST = 'exampledungeon:chests/'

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
        for x in range(4, self.sx, 8):
            for z in range(4, self.sz, 8): self.set(x, self.h - 1, z, name)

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
        print(f'{name}: {self.sx}x{self.h}x{self.sz}, {len(blocks)} blocks, {len(self.entities)} mobs')

# --- rooms --------------------------------------------------------------
def corridor(name, doors):
    r = Room(16, 16)
    r.shell('minecraft:deepslate_tiles', 'minecraft:deepslate_bricks', 'minecraft:deepslate_bricks')
    # solid everywhere except a 4-wide path from the centre to each door
    r.box(1, 1, 1, 14, 5, 14, 'minecraft:deepslate_bricks')
    for y in range(1, 5):
        for x in DOOR:
            for z in DOOR: r.clear(x, y, z)
        for side in doors:
            xs, zs = {'n': (DOOR, range(1, 10)), 's': (DOOR, range(6, 15)),
                      'w': (range(1, 10), DOOR), 'e': (range(6, 15), DOOR)}[side]
            for x in xs:
                for z in zs: r.clear(x, y, z)
    for side in doors: r.door(side)
    r.set(7, 5, 7, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    r.add(7, 7, mob('zombie', 0.35, 'melee'))          # sometimes a lone zombie
    r.save(name)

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
    arm.lights(); arm.save('room_armory')

    # Mine: ore walls (purple wool becomes stone or ore; see processor_list/rooms/room_mine.json).
    mine = Room(16, 16)
    mine.shell('minecraft:cobblestone', 'minecraft:deepslate', 'minecraft:deepslate')   # locked outer walls and ceiling
    mine.door('e'); mine.door('w')
    mine.box(1, 1, 1, 14, 5, 3, 'minecraft:purple_wool')
    mine.box(1, 1, 12, 14, 5, 14, 'minecraft:purple_wool')
    for x in range(1, 15):   # ore in the ceiling too
        for z in (4, 11): mine.set(x, 5, z, 'minecraft:purple_wool')
    for x in (3, 8, 12):     # mine supports
        for z in (4, 11):
            mine.box(x, 1, z, x, 4, z, 'minecraft:oak_fence', {'east': 'false', 'west': 'false', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
        mine.box(x, 5, 4, x, 5, 11, 'minecraft:oak_planks')
    for x in range(1, 15): mine.set(x, 1, 7, 'minecraft:rail', {'shape': 'east_west', 'waterlogged': 'false'})
    mine.chest(5, 9, 'ores', 'north')
    mine.set(10, 1, 9, 'minecraft:iron_ore'); mine.set(11, 1, 9, 'minecraft:coal_ore')
    mine.add(6, 5, mob('zombie', 0.7, 'miner'))
    mine.add(11, 6, mob('skeleton', 0.5, 'ranged'))
    for x in (3, 8, 12):     # lanterns hang from the beams
        mine.set(x, 4, 7, 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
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
    crypt.lights('minecraft:sea_lantern'); crypt.save('room_crypt')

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
    rest.lights(); rest.save('rest_campfire')

    # Boss arena: big and tall (a wither needs room to fly). No mobs saved in it: Endless Generation
    # spawns the floor's boss (config bossMobs) when a player walks in, and opens the way down in the
    # middle (the 3x3 inside the gilded ring) once the boss is dead.
    boss = Room(32, 32, h=14)
    boss.shell('minecraft:polished_blackstone_bricks', 'minecraft:red_nether_bricks', 'minecraft:nether_bricks')
    boss.door('s', 0)
    for i in range(13, 18):
        for j in (13, 17):
            boss.set(i, 0, j, 'minecraft:gilded_blackstone'); boss.set(j, 0, i, 'minecraft:gilded_blackstone')
    for x, z in ((6, 6), (25, 6), (6, 25), (25, 25)):
        boss.box(x, 1, z, x + 1, 12, z + 1, 'minecraft:polished_blackstone')
    boss.lights('minecraft:shroomlight'); boss.save('boss_arena')

main()
