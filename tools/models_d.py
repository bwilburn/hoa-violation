"""Game-only variants of the mockup models: empty planters, deflated inflatables, light strings, etc."""
import math
from vox import M, hsh
import models_a as A
import models_b as B
import models_c as C

W = 'f6f5ef'; BLACK = '1c1c20'; RED = 'd32f2f'; IRON = '2a2a2e'; SOIL = '5a3b22'

# colours that the game tints (flamingo body, each tire of a stack)
FLAMINGO_TINT = {'ffffff': 0, 'dedede': 0}
TIRE_BODY = ['fffff0', 'fffff1', 'fffff2']
TIRE_TREAD = ['e6e6e0', 'e6e6e1', 'e6e6e2']
TIRE_TINT = {c: i for i, c in enumerate(TIRE_BODY)} | {c: i for i, c in enumerate(TIRE_TREAD)}
# what those colours look like in the palette texture (white-ish, so the tint shows true)
GOOSE_TINT = {'fffffa': 0, 'e9e9e4': 0}
TINT_TEXTURE = {'ffffff': 'ffffff', 'dedede': 'd8d8d8', 'fffffa': 'ffffff', 'e9e9e4': 'cfcfcf',
                'fffff0': 'ffffff', 'fffff1': 'ffffff', 'fffff2': 'ffffff',
                'e6e6e0': 'dcdcdc', 'e6e6e1': 'dcdcdc', 'e6e6e2': 'dcdcdc'}


def flamingo(pose):
    return A.flamingo(pose, 'ffffff', 'dedede')


def toilet_empty():
    m = M(); P = 'f2f1ec'; P2 = 'e4e3dc'
    m.box(5, 0, 5, 11, 4, 11, P)
    m.box(4, 4, 4, 12, 7, 13, P); m.clr(5, 5, 6, 11, 7, 12)
    m.box(5, 5, 6, 11, 6, 12, SOIL)
    m.box(4, 4, 1, 12, 13, 4, P); m.box(4, 13, 0, 12, 14, 5, P2)
    m.box(5, 7, 4, 11, 12, 5, P2)
    m.set(11, 11, 4, '9aa0a6'); m.set(11, 11, 5, '9aa0a6')
    return m


def tires(n):
    """n tires stacked in one block; treads are horizontal bands so the model stays small."""
    m = M()
    for i in range(n):
        y0 = 4 * i
        for x in range(2, 14):
            for z in range(2, 14):
                if min(x - 2, 13 - x) + min(z - 2, 13 - z) < 3:
                    continue
                hole = 5 <= x <= 10 and 5 <= z <= 10 and (min(x - 5, 10 - x) + min(z - 5, 10 - z) >= 1)
                for y in range(y0, y0 + 4):
                    if hole:
                        if y == y0 + 2 and i == n - 1:
                            m.set(x, y, z, SOIL)
                        continue
                    m.set(x, y, z, TIRE_TREAD[i] if y in (y0 + 1, y0 + 2) and not (4 <= x <= 11 and 4 <= z <= 11) else TIRE_BODY[i])
    return m


def turkey_flat():
    m = M()
    m.box(4, 0, 0, 12, 3, 3, '3a3d44')
    m.ell(8, 0.8, 9, 7, 1.7, 6.3, '8a5a2b')
    for x in range(2, 14):
        for z in range(4, 8):
            if (x, 1, z) in m.v or (x, 0, z) in m.v:
                m.set(x, 2, z, ['c0392b', 'f39c12', 'f1c40f'][(x // 2) % 3])
    m.box(7, 2, 8, 13, 3, 13, BLACK); m.box(8, 3, 9, 12, 5, 12, BLACK)
    m.set(9, 3, 12, 'f2c230'); m.set(10, 3, 12, 'f2c230')
    m.box(3, 2, 10, 6, 3, 13, 'd9b382'); m.set(4, 2, 13, RED)
    return m


def ghost_flat():
    m = M()
    m.ell(8, 0.8, 8, 7, 1.7, 7, W)
    for x, z in ((6, 9), (6, 10), (9, 9), (9, 10), (7, 12), (8, 12)):
        m.set(x, 2, z, BLACK)
    m.box(3, 2, 4, 6, 3, 7, W); m.box(11, 2, 5, 13, 3, 8, W)
    return m


def zapper_off():
    m = B.zapper()
    m.paint(lambda x, y, z, c: {'!8f7bff': '4f4a78', '!e9e4ff': '77739a'}.get(c))
    return m


def string_lights(dz=0):
    m = M()
    bulbs = ['!ff3b30', '!3ddc53', '!3aa0ff', '!ffd60a', '!ff5fd2']
    i = 0
    for x in range(16):
        y = 13 - round(3 * math.sin(math.pi * (x + .5) / 16))
        m.set(x, y, dz, '1f4a1f')
        if x % 3 == 1:
            m.set(x, y - 1, dz, bulbs[i % 5]); m.set(x, y - 2, dz, bulbs[i % 5]); i += 1
    return m


def notice():
    m = M()
    rows = ["RRRRRRRR", "RRRRRRRR", "PPPPPPPP", "PKKKKKKP", "PPPPPPPP", "PKKKKPPP", "PPPPPPPP", "PKKKKKKP",
            "PPPPPPPP", "PPPPPRRP"]
    m.sprite(rows, {'R': 'd32f2f', 'P': 'fff2a8', 'K': '55534a'}, 4, 12, 0)
    m.set(7, 13, 0, '9aa0a6'); m.set(8, 13, 0, '9aa0a6')
    return m


def mailbox(flag_up):
    m = M(); Bx = '2f3338'
    m.box(7, 0, 7, 9, 10, 9, 'b8935a')
    m.box(5, 10, 3, 11, 14, 13, Bx); m.box(6, 14, 3, 10, 15, 13, Bx)
    m.paint(lambda x, y, z, c: '474c53' if c == Bx and z == 12 else None)
    m.set(7, 12, 12, 'f6f5ef'); m.set(8, 12, 12, 'f6f5ef')
    m.set(8, 14, 13, '9aa0a6')
    if flag_up:
        m.box(11, 11, 9, 12, 12, 10, 'e02b2b'); m.box(11, 12, 9, 12, 17, 10, 'e02b2b'); m.box(11, 15, 7, 12, 17, 9, 'e02b2b')
        m.set(8, 11, 13, 'f6f5ef'); m.set(7, 11, 13, 'f6f5ef')
    else:
        m.box(11, 11, 5, 12, 12, 10, 'e02b2b'); m.box(11, 11, 4, 12, 13, 6, 'e02b2b')
    return m


def shear(m, sign):
    """Leans a model sideways: each band of 9 rows moves one more pixel over. Used for the ghost's wobble."""
    out = M()
    for (x, y, z), c in m.v.items():
        out.set(x + sign * (y // 9), y, z, c)
    return out


def couch_half(right):
    full = B.couch()
    m = M()
    for (x, y, z), c in full.v.items():
        if right and x >= 16:
            m.set(x - 16, y, z, c)
        if not right and x < 16:
            m.set(x, y, z, c)
    return m


WHIRL = ['e23b3b', 'f08a1c', 'f6d32d', '3bb54a', '2bb3b1', '2f7de1', '7b3fb5', 'f277a6']  # clockwise from the top
