#!/usr/bin/env python3
"""Generates every resource file of the HOA Violation mod from the voxel models:
block models (with the 16 sign-style directions), palette textures, blockstates, item models and icons,
loot tables, recipes, advancements and the language file. Re-run after changing a model.

    python3 tools/gen_assets.py
"""
import json, math, shutil, sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import models_a as A
import models_b as B
import models_c as C
import models_d as D
from vox import M

MOD = 'hoaviolation'
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets' / MOD
DATA = RES / 'data' / MOD
JAVA_GEN = ROOT / 'src/main/java/network/wilburn/hoaviolation/Gen.java'

for d in (ASSETS / 'models', ASSETS / 'blockstates', ASSETS / 'textures', DATA / 'recipe', DATA / 'loot_table', DATA / 'advancement'):
    shutil.rmtree(d, ignore_errors=True)


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, separators=(',', ':')) + '\n')


def hx(c):
    c = c.lstrip('!#')
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


# ----------------------------------------------------------------------------- voxels -> block model
def mesh(vox):
    used, boxes = set(), []
    for key in sorted(vox, key=lambda k: (k[1], k[2], k[0])):
        if key in used:
            continue
        c = vox[key]
        x, y, z = key
        ok = lambda p: p in vox and p not in used and vox[p] == c
        x1 = x + 1
        while ok((x1, y, z)):
            x1 += 1
        z1 = z + 1
        while all(ok((xx, y, z1)) for xx in range(x, x1)):
            z1 += 1
        y1 = y + 1
        while all(ok((xx, y1, zz)) for xx in range(x, x1) for zz in range(z, z1)):
            y1 += 1
        for xx in range(x, x1):
            for yy in range(y, y1):
                for zz in range(z, z1):
                    used.add((xx, yy, zz))
        boxes.append((x, y, z, x1, y1, z1, c))
    return boxes


def visible_faces(vox, b):
    x0, y0, z0, x1, y1, z1, _ = b
    out = []
    checks = {
        'down': [(x, y0 - 1, z) for x in range(x0, x1) for z in range(z0, z1)],
        'up': [(x, y1, z) for x in range(x0, x1) for z in range(z0, z1)],
        'north': [(x, y, z0 - 1) for x in range(x0, x1) for y in range(y0, y1)],
        'south': [(x, y, z1) for x in range(x0, x1) for y in range(y0, y1)],
        'west': [(x0 - 1, y, z) for y in range(y0, y1) for z in range(z0, z1)],
        'east': [(x1, y, z) for y in range(y0, y1) for z in range(z0, z1)],
    }
    for face, cells in checks.items():
        if not all(c in vox for c in cells):
            out.append(face)
    return out


ANGLES = [('', 0), ('_a', -22.5), ('_b', -45), ('_c', 22.5)]
DIMS = {}


def palette_of(models):
    cols = []
    for m in models:
        for c in m.v.values():
            if c not in cols:
                cols.append(c)
    assert len(cols) <= 256, len(cols)
    return cols


def write_texture(name, cols, frames=None):
    """frames: optional list of colour lists (same length as cols) for an animated palette."""
    frames = frames or [cols]
    im = Image.new('RGBA', (16, 16 * len(frames)), (0, 0, 0, 0))
    for f, fc in enumerate(frames):
        for i, c in enumerate(fc):
            c2 = D.TINT_TEXTURE.get(c, c)
            im.putpixel((i % 16, 16 * f + i // 16), hx(c2) + (255,))
        # fill the unused pixels with the first colour so particles never show holes
        for i in range(len(fc), 256):
            im.putpixel((i % 16, 16 * f + i // 16), hx(D.TINT_TEXTURE.get(fc[0], fc[0])) + (255,))
    p = ASSETS / 'textures/block' / f'{name}.png'
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)


def write_model(name, m, tex, cols, tint=None, rot16=True):
    """Writes block/<name>[_a|_b|_c].json for voxel model m, textured from palette `tex`."""
    tint = tint or {}
    vox = m.v
    elements = []
    for b in mesh(vox):
        x0, y0, z0, x1, y1, z1, c = b
        assert min(x0, y0, z0) >= -16 and max(x1, y1, z1) <= 32, (name, b)
        i = cols.index(c)
        u, v = i % 16, i // 16
        face = {'uv': [u + .2, v + .2, u + .8, v + .8], 'texture': '#t'}
        if c in tint:
            face['tintindex'] = tint[c]
        faces = {f: face for f in visible_faces(vox, b)}
        if not faces:
            continue
        el = {'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': faces}
        if c.startswith('!'):
            el['shade'] = False
        elements.append(el)
    for suffix, angle in (ANGLES if rot16 else ANGLES[:1]):
        els = elements
        if angle:
            els = [dict(e, rotation={'origin': [8, 8, 8], 'axis': 'y', 'angle': angle}) for e in elements]
        dump(ASSETS / 'models/block' / f'{name}{suffix}.json', {
            'parent': 'minecraft:block/block',
            'textures': {'t': f'{MOD}:block/{tex}', 'particle': f'{MOD}:block/{tex}'},
            'elements': els,
        })
    return len(elements)


def dims(block_id, models):
    """Half-width (around the block centre) and height of the hit box, in pixels."""
    r, h = 0, 0
    for m in models:
        for (x, y, z) in m.v:
            r = max(r, abs(x + .5 - 8) + .5, abs(z + .5 - 8) + .5)
            h = max(h, y + 1)
    DIMS[block_id] = (int(min(8, max(3, math.ceil(r)))), int(min(16, max(2, h))))


def r16(model, props=''):
    out = {}
    for r in range(16):
        q, mm = divmod(r, 4)
        y = (90 * (q + (1 if mm == 3 else 0))) % 360
        v = {'model': f'{MOD}:block/{model}{ANGLES[mm][0]}'}
        if y:
            v['y'] = y
        out[','.join(x for x in (props, f'rotation={r}') if x)] = v
    return out


FACING_Y = {'south': 0, 'west': 90, 'north': 180, 'east': 270}


def facing4(model, props=''):
    out = {}
    for f, y in FACING_Y.items():
        v = {'model': f'{MOD}:block/{model}'}
        if y:
            v['y'] = y
        out[','.join(x for x in (props, f'facing={f}') if x)] = v
    return out


def blockstate(block_id, variants):
    dump(ASSETS / 'blockstates' / f'{block_id}.json', {'variants': variants})


LANG = {}
BLOCK_ITEMS = {}      # block id -> (model for the item, tall?)
LOOT_SELF = []
STATS = []


def simple_block(block_id, name, model_fn, tall=False):
    m = model_fn()
    cols = palette_of([m])
    write_texture(block_id, cols)
    n = write_model(block_id, m, block_id, cols)
    blockstate(block_id, r16(block_id))
    dims(block_id, [m])
    LANG[f'block.{MOD}.{block_id}'] = name
    BLOCK_ITEMS[block_id] = (block_id, tall)
    LOOT_SELF.append(block_id)
    STATS.append((block_id, n))


# ----------------------------------------------------------------------------- the blocks
# porch goose
GOOSE = {'none': A.goose, 'rain_slicker': A.g_rain, 'santa_suit': A.g_santa, 'witch': A.g_witch, 'bunny': A.g_bunny,
         'pilgrim': A.g_pilgrim, 'superhero': A.g_hero, 'graduate': A.g_grad, 'beach_day': A.g_beach, 'pumpkin': A.g_pumpkin,
         'leather_cap': A.g_leather, 'banner_cape': A.g_banner}
gm = {k: f() for k, f in GOOSE.items()}
cols = palette_of(gm.values())
write_texture('porch_goose', cols)
variants = {}
for k, m in gm.items():
    STATS.append((f'goose_{k}', write_model(f'goose_{k}', m, 'porch_goose', cols, tint=D.GOOSE_TINT)))
    variants.update(r16(f'goose_{k}', f'outfit={k}'))
blockstate('porch_goose', variants)
dims('porch_goose', [gm['none']])
LANG[f'block.{MOD}.porch_goose'] = 'Porch Goose'
BLOCK_ITEMS['porch_goose'] = ('goose_none', True)
LOOT_SELF.append('porch_goose')

# flamingo (tinted by its dye colour)
fm = {'up': D.flamingo('up'), 'down': D.flamingo('down')}
cols = palette_of(fm.values())
write_texture('flamingo', cols)
variants = {}
for k, m in fm.items():
    STATS.append((f'flamingo_{k}', write_model(f'flamingo_{k}', m, 'flamingo', cols, tint=D.FLAMINGO_TINT)))
    variants.update(r16(f'flamingo_{k}', f'pose={k}'))
blockstate('flamingo', variants)
dims('flamingo', [fm['up']])
LANG[f'block.{MOD}.flamingo'] = 'Lawn Flamingo'
BLOCK_ITEMS['flamingo'] = ('flamingo_up', True)
LOOT_SELF.append('flamingo')

simple_block('gnome_fishing', 'Fishing Gnome', A.gnome_fishing)
simple_block('gnome_wheelbarrow', 'Wheelbarrow Gnome', A.gnome_barrow)
simple_block('gnome_napping', 'Napping Gnome', A.gnome_nap)
simple_block('gnome_lantern', 'Lantern Gnome', A.gnome_lantern)
simple_block('toilet_planter', 'Toilet Planter', D.toilet_empty)

# tire planter: 1-3 tires in a block, each tinted separately
tm = {n: D.tires(n) for n in (1, 2, 3)}
cols = palette_of(tm.values())
write_texture('tire_planter', cols)
variants = {}
for n, m in tm.items():
    STATS.append((f'tire_planter_{n}', write_model(f'tire_planter_{n}', m, 'tire_planter', cols, tint=D.TIRE_TINT, rot16=False)))
    variants[f'tires={n}'] = {'model': f'{MOD}:block/tire_planter_{n}'}
blockstate('tire_planter', variants)
DIMS['tire_planter'] = (6, 4)
LANG[f'block.{MOD}.tire_planter'] = 'Tire Planter'
BLOCK_ITEMS['tire_planter'] = ('tire_planter_1', False)
LOOT_SELF.append('tire_planter')

simple_block('minecart_on_blocks', 'Minecart on Blocks', B.minecart)
simple_block('recliner', 'Recliner', B.recliner)
simple_block('cutout_gardener', 'Plywood Gardener', B.cutout_gardener)
simple_block('cutout_cow', 'Plywood Cow', B.cutout_cow)
simple_block('sign_beware_of_dog', '"Beware of Dog" Sign', B.sign_cat)
simple_block('sign_live_laugh_mine', '"Live Laugh Mine" Sign', B.sign_heart)
simple_block('sign_creeper_crossing', '"Creeper Crossing" Sign', B.sign_crossing)
simple_block('plastic_owl', 'Plastic Owl', B.owl)
simple_block('wind_chimes', 'Wind Chimes', B.chimes, tall=True)
simple_block('gazing_ball', 'Gazing Ball', B.gazing_ball, tall=True)
simple_block('plastic_deer', 'Plastic Deer', B.deer, tall=True)

# lawn couch: two halves, four directions
cm = {'left': D.couch_half(False), 'right': D.couch_half(True)}
cols = palette_of(cm.values())
write_texture('lawn_couch', cols)
variants = {}
for part, m in cm.items():
    STATS.append((f'lawn_couch_{part}', write_model(f'lawn_couch_{part}', m, 'lawn_couch', cols, rot16=False)))
    variants.update(facing4(f'lawn_couch_{part}', f'part={part}'))
blockstate('lawn_couch', variants)
DIMS['lawn_couch'] = (8, 13)
LANG[f'block.{MOD}.lawn_couch'] = 'Lawn Couch'
BLOCK_ITEMS['lawn_couch'] = ('lawn_couch_left', False)

# string lights: against a wall, or pushed back against a fence's rails
lm = {'wall': D.string_lights(0), 'fence': D.string_lights(-7)}
cols = palette_of(lm.values())
write_texture('string_lights', cols)
variants = {}
for k, m in lm.items():
    write_model(f'string_lights_{k}', m, 'string_lights', cols, rot16=False)
    variants.update(facing4(f'string_lights_{k}', f'on_fence={"true" if k == "fence" else "false"}'))
blockstate('string_lights', variants)
LANG[f'block.{MOD}.string_lights'] = 'Year-Round Christmas Lights'
LOOT_SELF.append('string_lights')

# inflatables: up at night, flat by day
for bid, name, up, flat in (('inflatable_snowman', 'Inflatable Snowman', B.snowman, B.snowman_flat),
                            ('inflatable_turkey', 'Inflatable Turkey', B.turkey, D.turkey_flat)):
    ms = {'true': up(), 'false': flat()}
    cols = palette_of(ms.values())
    write_texture(bid, cols)
    variants = {}
    for k, m in ms.items():
        nm = f'{bid}_{"up" if k == "true" else "flat"}'
        STATS.append((nm, write_model(nm, m, bid, cols)))
        variants.update(r16(nm, f'inflated={k}'))
    blockstate(bid, variants)
    dims(bid, [ms['true']])
    LANG[f'block.{MOD}.{bid}'] = name
    BLOCK_ITEMS[bid] = (f'{bid}_up', True)
    LOOT_SELF.append(bid)

# the ghost: as the other inflatables, plus a wobble in the rain (leaning one way, then the other)
gup = B.ghost()
gm = {'up': gup, 'up_w1': D.shear(gup, 1), 'up_w2': D.shear(gup, -1), 'flat': D.ghost_flat()}
cols = palette_of(gm.values())
write_texture('inflatable_ghost', cols)
variants = {}
for k, m in gm.items():
    STATS.append((f'inflatable_ghost_{k}', write_model(f'inflatable_ghost_{k}', m, 'inflatable_ghost', cols)))
variants.update(r16('inflatable_ghost_flat', 'inflated=false'))
for w, k in ((0, 'up'), (1, 'up_w1'), (2, 'up_w2')):
    variants.update(r16(f'inflatable_ghost_{k}', f'inflated=true,wobble={w}'))
blockstate('inflatable_ghost', variants)
dims('inflatable_ghost', [gup])
LANG[f'block.{MOD}.inflatable_ghost'] = 'Inflatable Ghost'
BLOCK_ITEMS['inflatable_ghost'] = ('inflatable_ghost_up', True)
LOOT_SELF.append('inflatable_ghost')

# bug zapper: lit at night
zm = {'true': B.zapper(), 'false': D.zapper_off()}
cols = palette_of(zm.values())
write_texture('bug_zapper', cols)
variants = {}
for k, m in zm.items():
    nm = f'bug_zapper_{"on" if k == "true" else "off"}'
    STATS.append((nm, write_model(nm, m, 'bug_zapper', cols)))
    variants.update(r16(nm, f'lit={k}'))
blockstate('bug_zapper', variants)
dims('bug_zapper', [zm['true']])
LANG[f'block.{MOD}.bug_zapper'] = 'Bug Zapper'
BLOCK_ITEMS['bug_zapper'] = ('bug_zapper_on', True)
LOOT_SELF.append('bug_zapper')

# whirligig: the petal colours chase each other round the wheel; three speeds
wm = B.whirligig()
cols = palette_of([wm])
variants = {}
for speed, frametime in ((0, 8), (1, 4), (2, 2)):
    frames = []
    for k in range(8):
        frames.append([D.WHIRL[(D.WHIRL.index(c) - k) % 8] if c in D.WHIRL else c for c in cols])
    tex = f'whirligig_{speed}'
    write_texture(tex, cols, frames)
    dump(ASSETS / 'textures/block' / f'{tex}.png.mcmeta', {'animation': {'frametime': frametime}})
    STATS.append((tex, write_model(tex, wm, tex, cols)))
    variants.update(r16(tex, f'speed={speed}'))
blockstate('whirligig', variants)
dims('whirligig', [wm])
LANG[f'block.{MOD}.whirligig'] = 'Whirligig'
BLOCK_ITEMS['whirligig'] = ('whirligig_0', True)
LOOT_SELF.append('whirligig')

# mailbox: flag up when there is something to read
mm_ = {'true': D.mailbox(True), 'false': D.mailbox(False)}
cols = palette_of(mm_.values())
write_texture('mailbox', cols)
variants = {}
for k, m in mm_.items():
    nm = f'mailbox_{"up" if k == "true" else "down"}'
    STATS.append((nm, write_model(nm, m, 'mailbox', cols)))
    variants.update(r16(nm, f'flag={k}'))
blockstate('mailbox', variants)
dims('mailbox', [mm_['true']])
LANG[f'block.{MOD}.mailbox'] = 'Mailbox'
BLOCK_ITEMS['mailbox'] = ('mailbox_down', False)
LOOT_SELF.append('mailbox')

# the nailed-up notice
nm_ = D.notice()
cols = palette_of([nm_])
write_texture('violation_notice', cols)
write_model('violation_notice', nm_, 'violation_notice', cols, rot16=False)
blockstate('violation_notice', facing4('violation_notice'))
LANG[f'block.{MOD}.violation_notice'] = 'Violation Notice'

# ----------------------------------------------------------------------------- item models
for bid, (model, tall) in BLOCK_ITEMS.items():
    s = 0.42 if tall else 0.6
    dump(ASSETS / 'models/item' / f'{bid}.json', {
        'parent': f'{MOD}:block/{model}',
        'display': {
            'gui': {'rotation': [30, 45, 0], 'translation': [0, -1.5 if tall else 0, 0], 'scale': [s, s, s]},
            'fixed': {'rotation': [0, 180, 0], 'translation': [0, -2 if tall else 0, 0], 'scale': [0.5, 0.5, 0.5]},
        }})
FLAT = {}


def flat_item(item_id, name, rows, pal):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), item_id
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                im.putpixel((x, y), hx(pal[ch]) + (255,))
    p = ASSETS / 'textures/item' / f'{item_id}.png'
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)
    dump(ASSETS / 'models/item' / f'{item_id}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{item_id}'}})
    LANG[f'item.{MOD}.{item_id}'] = name


SHIRT = ["................",
         "................",
         "...MMM....MMM...",
         "..MMMMTTTTMMMM..",
         ".MMMMMMTTMMMMMM.",
         "MMMMMMMMMMMMMMMM",
         "MMM.MMMEEMMM.MMM",
         ".M..MMEEEEMM..M.",
         "....MMEEEEMM....",
         "....MMMEEMMM....",
         "....MMMMMMMM....",
         "....MMMMMMMM....",
         "....MMMMMMMM....",
         "....TTTTTTTT....",
         "................",
         "................"]
OUTFITS = [  # id, name, main, trim, emblem
    ('rain_slicker', 'Goose Rain Slicker', 'f5cf2e', 'd9b320', 'f5cf2e'),
    ('santa_suit', 'Goose Santa Suit', 'c62828', 'ffffff', '26262b'),
    ('witch', 'Goose Witch Costume', '2a2a33', '7b3fb5', '2a2a33'),
    ('bunny', 'Goose Bunny Costume', 'cdbcf0', 'f4a6c0', 'ffffff'),
    ('pilgrim', 'Goose Pilgrim Outfit', '26262b', 'ffffff', 'f2c230'),
    ('superhero', 'Goose Superhero Suit', '2456c9', 'd32f2f', 'f2c230'),
    ('graduate', 'Goose Graduation Gown', '1f1f25', 'c9a227', '1f1f25'),
    ('beach_day', 'Goose Beach Shirt', '19a3a3', 'ffd23f', 'ff5fa2'),
]
for oid, name, main, trim, emb in OUTFITS:
    flat_item(f'outfit_{oid}', name, SHIRT, {'M': main, 'T': trim, 'E': emb})
flat_item('seasonal_wardrobe', 'Goose Seasonal Wardrobe', [
    "................",
    ".BBBBBBBBBBBBBB.",
    ".BWWWWWWBWWWWWB.",
    ".BWRRRWWBWYYYWB.",
    ".BWRRRWWBWYYYWB.",
    ".BWRRRWWBWYYYWB.",
    ".BWWWWWKBKWWWWB.",
    ".BWWWWWKBKWWWWB.",
    ".BWGGGWWBWPPPWB.",
    ".BWGGGWWBWPPPWB.",
    ".BWGGGWWBWPPPWB.",
    ".BWWWWWWBWWWWWB.",
    ".BBBBBBBBBBBBBB.",
    ".BB..........BB.",
    "................",
    "................"], {'B': '7d5430', 'W': 'b8935a', 'R': 'c62828', 'Y': 'f5cf2e', 'G': '19a3a3', 'P': 'cdbcf0', 'K': 'f2c230'})
flat_item('flamingo_flock', 'Flamingo Flock', [
    "................",
    "..KP.......KP...",
    "..PP.......PP...",
    "...P..KP....P...",
    "...P..PP....P...",
    "..PPP..P...PPP..",
    ".PPPP..P..PPPP..",
    ".PPP..PPP..PPP..",
    "..L..PPPP...L...",
    "..L..PPP....L...",
    "..L...L.....L...",
    "..L...L.....L...",
    "......L.........",
    "......L.........",
    "................",
    "................"], {'P': 'f277a6', 'K': '1c1c20', 'L': '3b3b40'})
flat_item('push_mower', 'Push Mower', [
    "..............KK",
    ".............WW.",
    "............WW..",
    "...........WW...",
    "..........WW....",
    ".........WW.....",
    "........WW......",
    ".......WW.......",
    "......WW........",
    "..KKKGGGG.......",
    ".KKKKKSRSR......",
    ".KKRKKRSRS......",
    ".KKKKKSRSR......",
    "..KKK...........",
    "................",
    "................"], {'K': '2a2a2e', 'W': 'c9a36b', 'G': '2e7d32', 'S': 'c9ced6', 'R': 'c0392b'})
# The mower in a hand is drawn by the game code (client/MowerRender): body, wheels and reel, so the last two can turn.
# While the player is pushing it, the held sprite is shrunk to nothing; in the hotbar and on the ground it stays.
_mower_parts = [('push_mower_body', C.held_mower_body()), ('push_mower_wheels', C.held_mower_wheels()),
                ('push_mower_reel', C.held_mower_reel())]
_mower_cols = palette_of([m for _, m in _mower_parts])
write_texture('push_mower_parts', _mower_cols)
for _name, _m in _mower_parts:
    write_model(_name, _m, 'push_mower_parts', _mower_cols, rot16=False)
dump(ASSETS / 'models/item/push_mower.json', {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/push_mower'},
    'overrides': [{'predicate': {f'{MOD}:pushing': 1}, 'model': f'{MOD}:item/push_mower_pushing'}]})
dump(ASSETS / 'models/item/push_mower_pushing.json', {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/push_mower'},
    'display': {ctx: {'scale': [0, 0, 0]} for ctx in
                ('thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand')}})
flat_item('violation_notice', 'Violation Notice', [
    "................",
    "...RRRRRRRRRR...",
    "...RWWRWWRWWR...",
    "...RRRRRRRRRR...",
    "...PPPPPPPPPP...",
    "...PKPKKKKKKP...",
    "...PPPPPPPPPP...",
    "...PKPKKKKPPP...",
    "...PPPPPPPPPP...",
    "...PBPKKKKKKP...",
    "...PPPPPPPPPP...",
    "...PBPKKKPPPP...",
    "...PPPPPPPPPP...",
    "...PPPPPPKKKP...",
    "...PPPPPPPPPP...",
    "................"], {'R': 'b3261e', 'W': 'ffffff', 'P': 'fff2a8', 'K': '55534a', 'B': '1c1c20'})
flat_item('clipboard', 'Inspector\'s Clipboard', [
    "................",
    "......SSSS......",
    "...BBBSSSSBBB...",
    "...BWWWWWWWWB...",
    "...BWKKKKKKWB...",
    "...BWWWWWWWWB...",
    "...BWKKKKWWWB...",
    "...BWWWWWWWWB...",
    "...BWKKKKKKWB...",
    "...BWWWWWWWWB...",
    "...BWKKKWWWWB...",
    "...BWWWWWWWWB...",
    "...BWWWWWWWWB...",
    "...BBBBBBBBBB...",
    "................",
    "................"], {'S': '9aa0a6', 'B': '8b5a2b', 'W': 'ffffff', 'K': '8a8f96'})
flat_item('string_lights', 'Year-Round Christmas Lights', [
    "................",
    "................",
    "GG............GG",
    "..GG........GG..",
    "..R.GG....GG.Y..",
    "..R...GGGG...Y..",
    ".....B....P.....",
    ".....B....P.....",
    "................",
    "GG............GG",
    "..GG........GG..",
    "..Y.GG....GG.B..",
    "..Y...GGGG...B..",
    ".....P....R.....",
    ".....P....R.....",
    "................"], {'G': '1f4a1f', 'R': 'ff3b30', 'Y': 'ffd60a', 'B': '3aa0ff', 'P': 'ff5fd2'})

# ----------------------------------------------------------------------------- the inspector's skin (64x64, player layout)
def inspector_skin():
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    SK = hx('e8b98f'); HAIR = hx('b9bcc2'); CD = hx('8c5a7a'); CD2 = hx('7a4c69'); SH = hx('f1efe6'); KH = hx('c8b68a')
    SHOE = hx('4a2f1c'); BLK = hx('1c1c20'); LENS = hx('cfe8ff'); MOUTH = hx('7a3b3b'); YEL = hx('f2c230')

    def rect(x, y, w, h, c):
        for i in range(x, x + w):
            for j in range(y, y + h):
                im.putpixel((i, j), c + (255,))
    # head: top (8,0) bottom (16,0) right (0,8) front (8,8) left (16,8) back (24,8)
    rect(8, 0, 8, 8, HAIR); rect(16, 0, 8, 8, SK)
    for x0 in (0, 8, 16, 24):
        rect(x0, 8, 8, 8, SK)
    rect(24, 8, 8, 8, HAIR); rect(0, 8, 8, 3, HAIR); rect(16, 8, 8, 3, HAIR); rect(8, 8, 8, 2, HAIR)
    rect(0, 8, 3, 6, HAIR); rect(21, 8, 3, 6, HAIR)
    rect(9, 11, 6, 1, BLK); rect(10, 12, 1, 1, LENS); rect(13, 12, 1, 1, LENS)
    rect(9, 12, 1, 1, BLK); rect(11, 12, 2, 1, BLK); rect(14, 12, 1, 1, BLK)
    rect(11, 14, 2, 1, MOUTH); rect(10, 15, 1, 1, MOUTH); rect(13, 15, 1, 1, MOUTH)
    # body: top (20,16) front (20,20) right (16,20) left (28,20) back (32,20)
    rect(16, 16, 24, 16, CD); rect(20, 20, 8, 12, CD)
    rect(23, 20, 2, 12, SH); rect(22, 20, 1, 3, SH); rect(25, 20, 1, 3, SH)
    for y in (22, 25, 28):
        rect(26, y, 1, 1, YEL)
    rect(16, 30, 24, 2, CD2)
    # arms (right 40,16 ; left 32,48): sleeves with hands
    for ax, ay in ((40, 16), (32, 48)):
        rect(ax, ay, 16, 16, CD); rect(ax, ay + 14, 16, 2, SK); rect(ax, ay + 12, 16, 2, CD2)
    # legs (right 0,16 ; left 16,48)
    for lx, ly in ((0, 16), (16, 48)):
        rect(lx, ly, 16, 16, KH); rect(lx, ly + 14, 16, 2, SHOE); rect(lx + 4, ly, 8, 4, SHOE)
    p = ASSETS / 'textures/entity/inspector.png'
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)


inspector_skin()

# ----------------------------------------------------------------------------- loot tables
def self_drop(block_id, item=None, condition=None):
    entry = {'type': 'minecraft:item', 'name': f'{MOD}:{item or block_id}'}
    pool = {'rolls': 1, 'entries': [entry], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}
    if condition:
        pool['conditions'].append(condition)
    dump(DATA / 'loot_table/blocks' / f'{block_id}.json', {'type': 'minecraft:block', 'pools': [pool]})


for b in LOOT_SELF:
    self_drop(b)
# like a bed: only one half carries the drop, and removing either half takes the other with it
self_drop('lawn_couch', condition={'condition': 'minecraft:block_state_property', 'block': f'{MOD}:lawn_couch', 'properties': {'part': 'left'}})
dump(DATA / 'loot_table/blocks/violation_notice.json', {'type': 'minecraft:block', 'pools': []})

# ----------------------------------------------------------------------------- recipes
RECIPES = []


def ing(x):
    return {'tag': x[1:]} if x.startswith('#') else {'item': x if ':' in x else f'minecraft:{x}'}


def shaped(name, result, pattern, key, count=1):
    RECIPES.append(name)
    dump(DATA / 'recipe' / f'{name}.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
        'key': {k: ing(v) for k, v in key.items()}, 'result': {'id': f'{MOD}:{result}', 'count': count}})


def shapeless(name, result, items, count=1):
    RECIPES.append(name)
    dump(DATA / 'recipe' / f'{name}.json', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [ing(i) for i in items], 'result': {'id': f'{MOD}:{result}', 'count': count}})


shaped('porch_goose', 'porch_goose', [' C ', 'CCC', 'O O'], {'C': 'white_concrete', 'O': 'orange_dye'})
shaped('flamingo', 'flamingo', ['P  ', 'PP ', ' N '], {'P': 'pink_wool', 'N': 'iron_nugget'})
shapeless('flamingo_flock', 'flamingo_flock', [f'{MOD}:flamingo'] * 3)
for gid, extra in (('gnome_fishing', 'fishing_rod'), ('gnome_wheelbarrow', 'flower_pot'), ('gnome_napping', 'white_carpet'), ('gnome_lantern', 'lantern')):
    shaped(gid, gid, [' R ', 'TWT', 'TXT'], {'R': 'red_wool', 'W': 'white_wool', 'T': 'terracotta', 'X': extra})
shaped('toilet_planter', 'toilet_planter', ['Q  ', 'QBQ', ' Q '], {'Q': 'quartz_block', 'B': 'bucket'})
shaped('tire_planter', 'tire_planter', ['KKK', 'KDK', 'KKK'], {'K': 'dried_kelp', 'D': 'black_dye'})
shaped('minecart_on_blocks', 'minecart_on_blocks', [' M ', 'A A', 'A A'], {'M': 'minecart', 'A': 'andesite'})
shaped('recliner', 'recliner', ['W  ', 'WWL', 'PPP'], {'W': 'green_wool', 'L': 'lever', 'P': '#minecraft:planks'})
shaped('lawn_couch', 'lawn_couch', ['WWW', 'WWW', 'P P'], {'W': 'orange_wool', 'P': '#minecraft:planks'})
shaped('cutout_gardener', 'cutout_gardener', [' D ', 'PPP', ' S '], {'D': 'blue_dye', 'P': '#minecraft:planks', 'S': 'stick'})
shaped('cutout_cow', 'cutout_cow', [' D ', 'PPP', ' S '], {'D': 'black_dye', 'P': '#minecraft:planks', 'S': 'stick'})
shapeless('sign_beware_of_dog', 'sign_beware_of_dog', ['#minecraft:signs', 'bone', 'cod'])
shapeless('sign_live_laugh_mine', 'sign_live_laugh_mine', ['#minecraft:signs', 'pink_dye', 'cobblestone'])
shapeless('sign_creeper_crossing', 'sign_creeper_crossing', ['#minecraft:signs', 'yellow_dye', 'gunpowder'])
shaped('string_lights', 'string_lights', ['SSS', 'RGB'], {'S': 'string', 'R': 'red_dye', 'G': 'glowstone_dust', 'B': 'blue_dye'}, count=6)
for iid, wool, extra in (('inflatable_snowman', 'white_wool', 'snow_block'), ('inflatable_turkey', 'brown_wool', 'feather'), ('inflatable_ghost', 'white_wool', 'soul_sand')):
    shaped(iid, iid, ['WWW', 'WXW', 'IRI'], {'W': wool, 'X': extra, 'I': 'iron_ingot', 'R': 'redstone'})
shaped('plastic_owl', 'plastic_owl', ['F F', 'BYB', ' B '], {'F': 'feather', 'B': 'brown_terracotta', 'Y': 'yellow_dye'})
shaped('bug_zapper', 'bug_zapper', [' I ', 'BAB', ' R '], {'I': 'iron_ingot', 'B': 'iron_bars', 'A': 'amethyst_shard', 'R': 'redstone_torch'})
shaped('whirligig', 'whirligig', [' P ', 'PNP', ' S '], {'P': 'paper', 'N': 'iron_nugget', 'S': 'stick'})
shaped('wind_chimes', 'wind_chimes', [' W ', 'SSS', 'CCC'], {'W': '#minecraft:wooden_slabs', 'S': 'string', 'C': 'copper_ingot'})
shaped('gazing_ball', 'gazing_ball', [' G ', ' S ', 'SSS'], {'G': 'blue_stained_glass', 'S': 'stone'})
shaped('plastic_deer', 'plastic_deer', ['W  ', 'WWW', 'S S'], {'W': 'brown_wool', 'S': 'stick'})
shaped('mailbox', 'mailbox', ['III', ' P ', ' F '], {'I': 'iron_ingot', 'P': 'paper', 'F': '#minecraft:fences'})
shaped('push_mower', 'push_mower', [' S ', ' S ', 'IHI'], {'S': 'stick', 'I': 'iron_ingot', 'H': 'shears'})
for oid, items in (('rain_slicker', ['yellow_wool', 'yellow_wool', 'slime_ball']), ('santa_suit', ['red_wool', 'red_wool', 'white_wool']),
                   ('witch', ['black_wool', 'black_wool', 'purple_dye']), ('bunny', ['white_wool', 'white_wool', 'carrot']),
                   ('pilgrim', ['black_wool', 'black_wool', 'gold_nugget']), ('superhero', ['blue_wool', 'blue_wool', 'red_wool']),
                   ('graduate', ['black_wool', 'black_wool', 'book']), ('beach_day', ['cyan_wool', 'cyan_wool', 'sunflower'])):
    shapeless(f'outfit_{oid}', f'outfit_{oid}', ['string'] + items)
shapeless('seasonal_wardrobe', 'seasonal_wardrobe', ['string', 'white_wool', 'clock', 'chest'])

# ----------------------------------------------------------------------------- advancements
dump(DATA / 'advancement/recipes/all.json', {
    'criteria': {'tick': {'trigger': 'minecraft:tick'}}, 'requirements': [['tick']],
    'rewards': {'recipes': [f'{MOD}:{r}' for r in RECIPES]}})


def adv(name, title, desc, icon, parent=None, frame='task', root=False):
    LANG[f'advancement.{MOD}.{name}'] = title
    LANG[f'advancement.{MOD}.{name}.desc'] = desc
    d = {'display': {'icon': {'id': f'{MOD}:{icon}'}, 'title': {'translate': f'advancement.{MOD}.{name}'},
                     'description': {'translate': f'advancement.{MOD}.{name}.desc'}, 'frame': frame,
                     'show_toast': not root, 'announce_to_chat': not root, 'hidden': False},
         'criteria': {'done': {'trigger': 'minecraft:tick' if root else 'minecraft:impossible'}}, 'requirements': [['done']]}
    if root:
        d['display']['background'] = 'minecraft:textures/block/grass_block_top.png'
    else:
        d['parent'] = f'{MOD}:{parent}'
    dump(DATA / 'advancement' / f'{name}.json', d)


adv('root', 'HOA Violation', 'Tacky lawn decorations, and a homeowners association that notices', 'porch_goose', root=True)
adv('curb_appeal', 'Curb Appeal', 'Place your first lawn decoration', 'flamingo', 'root')
adv('flock_together', 'Flock Together', 'Have ten flamingos on one lot', 'flamingo_flock', 'curb_appeal')
adv('best_dressed', 'Best Dressed', 'Put the porch goose in every outfit', 'outfit_santa_suit', 'curb_appeal', 'goal')
adv('lawn_enforcement', 'Lawn Enforcement', 'Mow an overgrown lot before the inspector arrives', 'push_mower', 'root')
adv('three_strikes', 'Three Strikes', 'Collect three violation notices', 'violation_notice', 'root', 'challenge')

# ----------------------------------------------------------------------------- language
LANG.update({
    f'itemGroup.{MOD}': 'HOA Violation',
    f'entity.{MOD}.inspector': 'HOA Inspector',
    f'entity.{MOD}.seat': 'Seat',
    f'message.{MOD}.honk': 'Honk!',
    f'message.{MOD}.goose_seasonal': 'Dressed for %s: %s. The goose changes its own outfit every month.',
    f'message.{MOD}.wardrobe_hint': 'Right-click a porch goose with the wardrobe',
    f'message.{MOD}.wardrobe_already': 'This goose already dresses itself. %s: %s',
    f'message.{MOD}.planter_wrong': 'Only flowers, saplings, mushrooms and cactus fit in a planter',
    f'message.{MOD}.tires_full': 'Three tires is as high as they stack',
    f'message.{MOD}.mailbox_claimed': 'Lot claimed: %s blocks in every direction from this mailbox',
    f'message.{MOD}.mailbox_summary': '%s\'s lot: tackiness %s (%s), notices start at %s. Lawn %s%% overgrown.',
    f'mailbox.{MOD}.title': 'Lot of %s',
    f'mailbox.{MOD}.association': 'Homeowners Association',
    f'mailbox.{MOD}.tackiness': 'Tackiness',
    f'mailbox.{MOD}.this_lot': 'This lot: %s',
    f'mailbox.{MOD}.starts_at': 'Notices start at %s.',
    f'mailbox.{MOD}.lawn': 'Lawn',
    f'mailbox.{MOD}.lawn_status': '%s%% overgrown. Notices over %s%%.',
    f'mailbox.{MOD}.radius': 'The lot reaches %s blocks in every direction.',
    f'mailbox.{MOD}.band.tasteful': 'Tasteful', f'mailbox.{MOD}.band.festive': 'Festive',
    f'mailbox.{MOD}.band.tacky': 'Tacky', f'mailbox.{MOD}.band.glorious': 'Glorious',
    f'notice.{MOD}.title': 'NOTICE OF VIOLATION',
    f'notice.{MOD}.association': 'Homeowners Association',
    f'notice.{MOD}.lot_of': 'Lot of: %s',
    f'notice.{MOD}.inspected': 'Inspected: day %s, dawn',
    f'notice.{MOD}.tacky': 'Excessive lawn ornamentation',
    f'notice.{MOD}.tacky.detail': 'Tackiness %s. Limit %s.',
    f'notice.{MOD}.grass': 'Grass exceeding one block in height',
    f'notice.{MOD}.grass.detail': '%s%% of the lawn.',
    f'notice.{MOD}.minecart': 'Inoperable minecart on blocks',
    f'notice.{MOD}.plumbing': 'Indoor plumbing displayed outdoors',
    f'notice.{MOD}.holiday': 'Holiday decorations out of season',
    f'notice.{MOD}.remedy': 'Remedy within 3 days. Or don\'t. We will simply write another one.',
    f'notice.{MOD}.signed': 'The Inspector',
    f'tooltip.{MOD}.outfit': 'Right-click a porch goose to dress it',
    f'tooltip.{MOD}.flock': 'Places three flamingos',
    f'tooltip.{MOD}.notice': 'Use to read',
    f'tooltip.{MOD}.mower': 'Hold it and walk through tall grass',
    f'tooltip.{MOD}.wardrobe': 'Right-click a porch goose with this',
    f'tooltip.{MOD}.wardrobe.monthly': 'It changes its own outfit every month',
    f'tooltip.{MOD}.wardrobe.now': '%s: %s',
    **{f'month.{MOD}.{i + 1}': m for i, m in enumerate(['January', 'February', 'March', 'April', 'May', 'June', 'July',
                                                        'August', 'September', 'October', 'November', 'December'])},
    **{f'outfit.{MOD}.{k}': v for k, v in {
        'none': 'nothing', 'rain_slicker': 'rain slicker', 'santa_suit': 'Santa suit', 'witch': 'witch costume',
        'bunny': 'bunny costume', 'pilgrim': 'pilgrim outfit', 'superhero': 'superhero suit', 'graduate': 'graduation gown',
        'beach_day': 'beach shirt', 'pumpkin': 'pumpkin', 'leather_cap': 'leather cap', 'banner_cape': 'banner cape'}.items()},
    f'{MOD}.configuration.title': 'HOA Violation',
    f'command.{MOD}.disabled': 'The HOA is turned off in the server settings',
    f'command.{MOD}.no_lot': 'You aren\'t standing on anyone\'s lot',
    f'command.{MOD}.inspected': 'Inspected %s\'s lot: tackiness %s (notices at %s), lawn %s%% overgrown (notices over %s%%). %s',
    f'command.{MOD}.notice': 'Notice issued.',
    f'command.{MOD}.clean': 'No violations.',
})
SUBTITLES = {
    'goose_honk': 'Goose honks', 'toilet_flush': 'Toilet flushes', 'blower_loop': 'Blower hums', 'inflate': 'Inflatable fills',
    'deflate': 'Inflatable sags', 'zapper_loop': 'Bug zapper buzzes', 'zap': 'Bug zapped', 'chime': 'Wind chimes ring',
    'whirligig_loop': 'Whirligig ticks', 'lights_loop': 'Lights hum', 'gnome_scrape': 'Something scrapes', 'mower': 'Mower clatters',
    'inspector_sigh': 'Inspector sighs', 'pen_scratch': 'Pen scratches', 'hammer_tap': 'Notice nailed up',
    'recliner_creak': 'Recliner creaks', 'spring_boing': 'Couch spring twangs'}
for k, v in SUBTITLES.items():
    LANG[f'subtitles.{MOD}.{k}'] = v
(ASSETS / 'lang').mkdir(parents=True, exist_ok=True)
(ASSETS / 'lang/en_us.json').write_text(json.dumps(dict(sorted(LANG.items())), indent=2, ensure_ascii=False) + '\n')

# sounds.json (the .ogg files come from gen_sounds.py)
snd = {}
for k in SUBTITLES:
    names = [f'{MOD}:chime{i}' for i in range(1, 5)] if k == 'chime' else [f'{MOD}:{k}']
    dist = {'blower_loop': 8, 'zapper_loop': 8, 'whirligig_loop': 6, 'lights_loop': 3}.get(k)
    snd[k] = {'subtitle': f'subtitles.{MOD}.{k}',
              'sounds': [({'name': n, 'attenuation_distance': dist} if dist else n) for n in names]}
dump(ASSETS / 'sounds.json', snd)

# ----------------------------------------------------------------------------- Gen.java (hit boxes)
lines = ['package network.wilburn.hoaviolation;', '', '/** Written by tools/gen_assets.py: hit-box half-width and height, in pixels, per block. */',
         'public final class Gen {', '    private Gen() {}', '', '    public static int[] dim(String id) {', '        return switch (id) {']
for k, (r, h) in sorted(DIMS.items()):
    lines.append(f'            case "{k}" -> new int[] {{{r}, {h}}};')
lines += ['            default -> new int[] {8, 16};', '        };', '    }', '}', '']
JAVA_GEN.parent.mkdir(parents=True, exist_ok=True)
JAVA_GEN.write_text('\n'.join(lines))

total = sum(n for _, n in STATS)
print(f'{len(STATS)} models, {total} cuboids, {len(RECIPES)} recipes, {len(LANG)} lang keys')
print('largest:', sorted(STATS, key=lambda s: -s[1])[:6])
