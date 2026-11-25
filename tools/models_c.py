"""The HOA: mailbox, inspector, notice on a door, mower, lawn stages."""
import math, random
from vox import M, hsh, GRASS

BLACK = '1c1c20'; YEL = 'f2c230'; WOOD = 'c9a36b'; SK = 'e8b98f'


def mailbox():
    m = M(); B = '2f3338'
    m.box(7, 0, 7, 9, 10, 9, 'b8935a')
    m.box(5, 10, 3, 11, 14, 13, B); m.box(6, 14, 3, 10, 15, 13, B)
    m.paint(lambda x, y, z, c: '474c53' if c == B and z == 12 else None)
    m.set(7, 12, 12, 'f6f5ef'); m.set(8, 12, 12, 'f6f5ef')              # number plate
    m.set(8, 14, 13, '9aa0a6')
    m.box(11, 11, 9, 12, 12, 10, 'e02b2b'); m.box(11, 12, 9, 12, 17, 10, 'e02b2b'); m.box(11, 15, 7, 12, 17, 9, 'e02b2b')
    m.set(8, 11, 13, 'f6f5ef'); m.set(7, 11, 13, 'f6f5ef')              # a letter sticking out
    return m


def inspector():
    m = M(); KH = 'c8b68a'; CD = '8c5a7a'; HAIR = 'b9bcc2'; SH = 'f1efe6'
    m.box(5, 0, 7, 8, 11, 10, KH); m.box(8, 0, 7, 11, 11, 10, KH)
    m.paint(lambda x, y, z, c: 'b5a377' if c == KH and x in (7, 8) and z == 9 else None)
    m.box(5, 0, 7, 8, 1, 11, '4a2f1c'); m.box(8, 0, 7, 11, 1, 11, '4a2f1c')
    m.box(5, 11, 6, 11, 21, 11, CD)
    for y in range(12, 21):
        m.decal(7, y, SH); m.decal(8, y, SH)
    for y in (13, 16, 19):
        m.decal(9, y, YEL)
    m.box(3, 12, 7, 5, 21, 10, CD); m.box(3, 11, 7, 5, 12, 10, SK)
    m.box(11, 15, 7, 13, 21, 10, CD); m.box(11, 14, 10, 13, 16, 13, CD); m.box(11, 14, 13, 13, 16, 14, SK)
    m.box(7, 13, 14, 14, 21, 15, '8b5a2b')                              # clipboard
    for x in range(8, 13):
        for y in range(14, 20):
            m.set(x, y, 15, 'ffffff' if y % 2 else 'c4c8cf')
    m.box(9, 20, 15, 12, 21, 16, '9aa0a6')
    m.box(5, 21, 5, 11, 28, 11, SK)
    m.paint(lambda x, y, z, c: HAIR if c == SK and y >= 21 and (y == 27 or z == 5 or (y >= 25 and z <= 7)) else None)
    m.box(7, 27, 2, 9, 30, 5, HAIR)
    for x in (5, 7, 8, 10):
        m.set(x, 25, 10, BLACK)
    m.set(6, 25, 10, 'cfe8ff'); m.set(9, 25, 10, 'cfe8ff')
    m.set(10, 25, 9, BLACK); m.set(10, 25, 8, BLACK)
    for x, y in ((7, 23), (8, 23), (6, 22), (9, 22)):
        m.set(x, y, 10, '7a3b3b')
    return m


def door_notice():
    m = M(); D = '9c6b3c'; F = '7d5430'
    m.box(0, 0, 6, 16, 32, 8, 'd9d2c0')                                # a bit of wall
    m.box(2, 0, 7, 14, 30, 9, D)
    m.paint(lambda x, y, z, c: F if c == D and (x in (2, 13) or y in (0, 29) or y == 15) else None)
    m.paint(lambda x, y, z, c: '8a5c33' if c == D and (4 <= x <= 6 or 9 <= x <= 11) and (3 <= y <= 12 or 18 <= y <= 27) else None)
    m.set(12, 14, 9, YEL); m.set(12, 13, 9, YEL)
    rows = ["RRRRRRRR", "RRRRRRRR", "PPPPPPPP", "PKKKKKKP", "PPPPPPPP", "PKKKKPPP", "PPPPPPPP", "PKKKKKKP",
            "PPPPPPPP", "PPPPPRRP"]
    m.sprite(rows, {'R': 'd32f2f', 'P': 'fff2a8', 'K': '55534a'}, 4, 26, 9)
    m.set(7, 27, 9, '9aa0a6'); m.set(8, 27, 9, '9aa0a6')
    m.box(0, 0, 9, 16, 1, 13, 'aaa9a2')                                # step
    return m


def mower():
    m = M(); G = '2e7d32'
    for x in (3, 12):
        m.box(x, 0, 9, x + 1, 6, 15, '2a2a2e')
        for y, z in ((0, 9), (0, 14), (5, 9), (5, 14)):
            m.v.pop((x, y, z), None)
        m.set(x, 2, 11, 'e02b2b'); m.set(x, 3, 11, 'e02b2b'); m.set(x, 2, 12, 'e02b2b'); m.set(x, 3, 12, 'e02b2b')
    for x in range(4, 12):
        for y in range(1, 5):
            for z in range(10, 14):
                if (y in (1, 4)) != (z in (10, 13)) or (y in (2, 3) and z in (11, 12) and False):
                    m.set(x, y, z, 'c9ced6' if (x + y + z) % 3 == 0 else 'c0392b')
    m.box(4, 5, 9, 12, 6, 10, G)
    for i in range(9):
        m.set(5, 5 + i, 9 - i, WOOD); m.set(10, 5 + i, 9 - i, WOOD)
    m.box(4, 14, 0, 12, 15, 1, WOOD); m.box(4, 14, 0, 6, 15, 1, '2a2a2e'); m.box(10, 14, 0, 12, 15, 1, '2a2a2e')
    return m


def lawn_stages():
    m = M(); rnd = random.Random(7)
    # block 1: freshly mown, with stripes
    for x in range(16):
        for z in range(16):
            m.set(x, -1, z, '74b257' if (x // 4) % 2 == 0 else '5f9e47')
    # block 2: getting shaggy
    for x in range(16, 32):
        for z in range(16):
            if rnd.random() < .45:
                for y in range(rnd.randint(1, 4)):
                    m.set(x, y, z, GRASS[rnd.randint(0, 3)])
    # block 3: violation
    for x in range(32, 48):
        for z in range(16):
            if rnd.random() < .7:
                h = rnd.randint(6, 19)
                for y in range(h):
                    m.set(x, y, z, ['4f8f3d', '5f9e47', '6aa84f', '427a33'][rnd.randint(0, 3)])
                if rnd.random() < .12:
                    m.set(x, h, z, 'e8dca0')
            elif rnd.random() < .15:
                m.set(x, 0, z, '3f8a2e'); m.set(x, 1, z, 'f6d32d')
    return m


MODELS = {
    'hoa-mailbox': (mailbox, 16, 16, 34),
    'hoa-inspector': (inspector, 16, 16, 34),
    'hoa-door': (door_notice, 16, 16, 34),
    'hoa-mower': (mower, 16, 16, 34),
    'hoa-lawn': (lawn_stages, 48, 16, 24),
}
