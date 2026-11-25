"""Planters, yard junk, and the decorations that do things."""
import math, random
from vox import M, hsh

W = 'f6f5ef'; ORANGE = 'f08a1c'; BLACK = '1c1c20'; YEL = 'f2c230'; RED = 'd32f2f'
STEM = '3f8a2e'; SOIL = '5a3b22'; WOOD = 'c9a36b'; IRON = '2a2a2e'


def flower(m, x, y, z, h, col, center='f6d32d', big=False):
    for i in range(h):
        m.set(x, y + i, z, STEM)
    t = y + h
    if big:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            m.set(x + dx, t, z + dz, col)
        m.set(x, t, z, center)
    else:
        m.set(x, t, z, col)
    return m


def tuft(m, x, z, h, y=0, col=None):
    for i in range(h):
        m.set(x, y + i, z, col or ['5f9e47', '6aa84f', '4f8f3d'][int(hsh(x, z, i) * 2.999)])


# ---------------------------------------------------------------- planters
def toilet():
    m = M(); P = 'f2f1ec'; P2 = 'e4e3dc'
    m.box(5, 0, 5, 11, 4, 11, P)
    m.box(4, 4, 4, 12, 7, 13, P); m.clr(5, 5, 6, 11, 7, 12)
    m.box(5, 5, 6, 11, 6, 12, SOIL)
    m.box(4, 4, 1, 12, 13, 4, P); m.box(4, 13, 0, 12, 14, 5, P2)
    m.box(5, 7, 4, 11, 12, 5, P2)
    m.set(11, 11, 4, '9aa0a6'); m.set(11, 11, 5, '9aa0a6')
    flower(m, 8, 6, 8, 5, 'e23b3b', big=True)
    flower(m, 6, 6, 10, 3, 'ffffff', big=False); m.set(6, 9, 10, 'f6d32d'); m.set(6, 10, 10, 'ffffff')
    flower(m, 10, 6, 10, 2, 'f277a6')
    flower(m, 9, 6, 6, 3, 'b06bd6')
    m.set(7, 8, 8, STEM); m.set(9, 9, 8, STEM)
    return m


def tire(m, y0, c='26262a', tread='3a3a41'):
    for x in range(2, 14):
        for z in range(2, 14):
            if min(x - 2, 13 - x) + min(z - 2, 13 - z) < 3:
                continue
            hole = 5 <= x <= 10 and 5 <= z <= 10 and (min(x - 5, 10 - x) + min(z - 5, 10 - z) >= 1)
            for y in range(y0, y0 + 4):
                if hole:
                    if y == y0 + 2:
                        m.set(x, y, z, SOIL)
                    continue
                edge = x in (2, 13) or z in (2, 13) or min(x - 2, 13 - x) + min(z - 2, 13 - z) == 3
                m.set(x, y, z, tread if edge and (x + z + y) % 2 == 0 else c)
    return m


def tire_plain():
    m = M(); tire(m, 0)
    for (x, z, col, h) in ((7, 7, 'f08a1c', 3), (9, 8, 'f6d32d', 2), (6, 9, 'f08a1c', 2), (8, 10, 'e23b3b', 3), (10, 6, 'f6d32d', 2)):
        flower(m, x, 3, z, h, col, big=(h == 3), center='7a3b00')
    return m


def tire_painted():
    m = M(); tire(m, 0, 'f4f4ee', 'dedfd6')
    for (x, z, col, h) in ((7, 7, 'f277a6', 3), (9, 9, 'b06bd6', 3), (6, 9, 'ffffff', 2), (9, 6, 'f277a6', 2)):
        flower(m, x, 3, z, h, col, big=(h == 3))
    return m


def tire_stack():
    m = M()
    tire(m, 0, 'f4f4ee', 'dedfd6'); tire(m, 4, 'e8478b', 'd13a7b'); tire(m, 8, '2bb3b1', '229c9a')
    rnd = random.Random(4)
    for i in range(14):                                   # a fern on top
        a = rnd.uniform(0, 6.28); L = rnd.randint(3, 6)
        for t in range(L):
            x = int(8 + math.cos(a) * t * 0.9); z = int(8 + math.sin(a) * t * 0.9)
            y = 11 + int(3.2 * math.sin(math.pi * (t + 1) / (L + 1.5)))
            m.set(x, y, z, ['3f8a2e', '4c9a35', '2f7526'][i % 3])
    return m


# ---------------------------------------------------------------- yard junk
def cinder(m, x, z):
    m.box(x, 0, z, x + 4, 3, z + 3, '9d9d98')
    m.set(x + 1, 2, z + 1, '5d5d5a'); m.set(x + 2, 2, z + 1, '5d5d5a')


def minecart():
    m = M(); G = '7d8087'
    for x, z in ((2, 4), (10, 4), (2, 10), (10, 10)):
        cinder(m, x, z)
    m.box(2, 3, 4, 14, 9, 13, G); m.clr(3, 5, 5, 13, 9, 12)
    m.box(3, 4, 5, 13, 5, 12, '4d4f55')
    m.paint(lambda x, y, z, c: 'a9acb3' if c == G and y == 8 else ('a0562b' if c == G and hsh(x, y, z, 'r') > 0.86 else None))
    m.box(6, 5, 6, 10, 6, 10, '6b4a2b')                    # junk inside
    for x, z, h in ((1, 14, 3), (3, 15, 2), (14, 2, 3), (0, 9, 2), (12, 15, 4), (15, 12, 2), (7, 15, 2)):
        tuft(m, x, z, h)
    m.set(12, 4, 15, 'f6d32d')
    return m


def recliner():
    m = M(); C = '7d8f3a'; C2 = '8c9f46'; D = '67772e'
    m.box(3, 0, 4, 13, 1, 12, '3b2a1a')
    m.box(3, 1, 3, 13, 6, 12, C)
    m.box(4, 6, 5, 12, 7, 12, C2)
    m.box(3, 6, 2, 13, 11, 5, C); m.box(3, 10, 1, 13, 15, 4, C); m.box(4, 12, 4, 12, 14, 5, C2)
    m.box(1, 3, 3, 3, 9, 12, D); m.box(13, 3, 3, 15, 9, 12, D)
    m.box(4, 4, 12, 12, 6, 16, C2); m.box(5, 2, 12, 11, 4, 13, '6f747b')
    for z in (6, 7):                                       # duct tape
        for y in range(3, 9):
            m.set(14, y, z, 'b9bdc2')
        m.set(13, 8, z, 'b9bdc2'); m.set(14, 8, z, 'b9bdc2')
    m.box(13, 9, 9, 15, 12, 11, 'c0392b'); m.box(13, 12, 9, 15, 13, 11, 'd9d9d9')   # a can on the arm
    return m


def couch():
    m = M(); pal = ['b5651d', 'b5651d', 'b5651d', 'a85a17', 'e3b23c', 'f0e2c0']

    def pat(x, y, z):
        return pal[int(hsh(x // 2, y // 2, z // 2, 'c') * 5.999)]
    m.box(1, 0, 4, 3, 1, 6, '3b2a1a'); m.box(29, 0, 4, 31, 1, 6, '3b2a1a')
    m.box(1, 0, 11, 3, 1, 13, '3b2a1a'); m.box(29, 0, 11, 31, 1, 13, '3b2a1a')
    m.box(1, 1, 3, 31, 6, 13, 'x'); m.box(1, 6, 2, 31, 13, 5, 'x')
    m.box(0, 3, 3, 3, 10, 13, 'x'); m.box(29, 3, 3, 32, 10, 13, 'x')
    m.box(3, 6, 5, 29, 7, 13, 'x')
    m.paint(lambda x, y, z, c: pat(x, y, z) if c == 'x' else None)
    m.paint(lambda x, y, z, c: '8a4a12' if y == 6 and x in (11, 20) and 5 <= z <= 12 else None)
    for y in (7, 8, 9):                                    # a spring that has had enough
        m.set(8 + (y % 2), y, 9, 'b9bdc2')
    m.box(30, 10, 6, 32, 12, 8, 'f6f5ef')                  # stuffing coming out of the arm
    return m


def cutout_gardener():
    m = M()
    rows = ["....DDDDDD....",
            "..DDDWDDDWDD..",
            ".DDWDDDDDDDWD.",
            "DDDDDDWDDDDDDD",
            "DLLLLLLLLLLLLD",
            "DLLHLLLLLLHLLD",
            "D.LLLLLLLLLL.D",
            "D..LLL..LLL..D",
            "S..SS....SS..S",
            "...SS....SS...",
            "...SS....SS...",
            "..BBB....BBB.."]
    m.sprite(rows, {'D': '2f62c4', 'W': 'ffffff', 'L': 'f4f4ee', 'H': 'e8478b', 'S': 'f0c29a', 'B': '26262b'}, 1, 11, 8)
    m.box(7, 0, 7, 9, 6, 8, WOOD)
    return m


def cutout_cow():
    m = M()
    rows = ["...........W..W.",
            "...........WWWW.",
            ".WWWKKWWWWWWKWW.",
            "WWKKKKWWWKKWWPP.",
            "WWKKKWWWWKKKW...",
            "WWWWWWWWWWKKW...",
            "KWWWWWWWWWWWW...",
            "KWWW.PP...WWW...",
            ".WW.......WW....",
            ".WW.......WW....",
            ".KK.......KK...."]
    m.sprite(rows, {'W': 'f6f5ef', 'K': '26262b', 'P': 'f4a6c0'}, 0, 10, 8)
    m.box(2, 0, 7, 3, 4, 8, WOOD); m.box(11, 0, 7, 12, 4, 8, WOOD)
    return m


def sign(rows, pal, y_top=13, x0=2):
    m = M()
    m.box(7, 0, 7, 9, 12, 8, WOOD)
    m.sprite(rows, pal, x0, y_top, 8)
    return m


def sign_cat():
    return sign(["RRRRRRRRRRRR", "YYYYYYYYYYYY", "YKYYKYYYYYYY", "YKKKKYYYYYKY", "YKKKKYYYYYKY", "YYKKKKKKKYKY",
                 "YYKKKKKKKKKY", "YYKKKKKKKKYY", "YYKYKYYKYKYY"], {'R': 'd32f2f', 'Y': 'ffe14d', 'K': '1c1c20'}, y_top=14)


def sign_heart():
    return sign(["CCCCCCCCCCCC", "CCPPCPPCCCCC", "CPPPPPPPCDDC", "CPPPPPPPCCCC", "CCPPPPPCCDDC",
                 "CCCPPPCCCCCC", "CCCCPCCCCDDC", "CCCCCCCCCCCC"], {'C': 'f3e6c8', 'P': 'e8478b', 'D': '8a6a4a'})


def sign_crossing():
    return sign([".....K.....", "....KYK....", "...KYYYK...", "..KYYKYYK..", ".KYYYKYYYK.", "KYYYYKYYYYK", ".KYYYYYYYK.",
                 "..KYYKYYK..", "...KYYYK...", "....KYK....", ".....K....."], {'Y': 'f6d32d', 'K': '1c1c20'}, y_top=17, x0=3)


def fence_lights():
    m = M(); F = 'b8935a'
    for x in (7, 23):
        m.box(x, 0, 7, x + 2, 13, 9, F)
    m.box(0, 5, 7, 32, 7, 8, 'a9844f'); m.box(0, 10, 7, 32, 12, 8, 'a9844f')
    bulbs = ['!ff3b30', '!3ddc53', '!3aa0ff', '!ffd60a', '!ff5fd2']
    i = 0
    for x in range(32):
        t = ((x - 8) % 16) / 16
        y = 13 - round(3 * math.sin(math.pi * t))
        m.set(x, y, 9, '1f4a1f')
        if x % 3 == 1:
            m.set(x, y - 1, 9, bulbs[i % 5]); m.set(x, y - 2, 9, bulbs[i % 5]); i += 1
    return m


# ---------------------------------------------------------------- inflatables
def snowman():
    m = M()
    m.box(4, 0, 1, 12, 3, 4, '3a3d44')                      # blower
    m.ell(8, 6, 8, 6.2, 6, 6.2, W); m.ell(8, 15.5, 8, 4.8, 4.8, 4.8, W); m.ell(8, 22.5, 8, 3.8, 3.8, 3.8, W)
    m.paint(lambda x, y, z, c: RED if c == W and y in (19, 20) else None)
    for y in (17, 18):
        m.decal(10, y, RED); m.decal(11, y, RED)
    m.decal(6, 23, BLACK); m.decal(9, 23, BLACK)
    for x in (6, 7, 8, 9):
        m.decal(x, 21, BLACK)
    z = m.front(8, 22); m.set(7, 22, z + 1, ORANGE); m.set(8, 22, z + 1, ORANGE); m.set(8, 22, z + 2, ORANGE)
    for y in (12, 15, 17):
        m.decal(8, y, BLACK)
    m.box(5, 26, 5, 11, 27, 11, BLACK); m.box(6, 27, 6, 10, 31, 10, BLACK); m.box(6, 27, 6, 10, 28, 10, RED)
    for i in range(4):
        m.set(13 + i, 16 + i // 2, 8, '6b4a2b'); m.set(2 - i, 16 + i // 2, 8, '6b4a2b')
    return m


def snowman_flat():
    m = M()
    m.box(4, 0, 1, 12, 3, 4, '3a3d44')
    m.ell(8, 0.8, 9, 7, 1.7, 6.3, W)
    m.box(2, 2, 9, 8, 3, 11, RED); m.box(2, 1, 11, 4, 2, 14, RED)
    m.box(7, 2, 6, 13, 3, 12, BLACK); m.box(8, 3, 7, 12, 6, 11, BLACK); m.box(8, 3, 7, 12, 4, 11, RED)
    m.set(5, 2, 12, ORANGE); m.set(5, 2, 13, ORANGE); m.set(6, 2, 13, ORANGE)
    m.set(10, 2, 13, BLACK); m.set(12, 2, 13, BLACK)
    return m


def turkey():
    m = M(); B = '8a5a2b'; T = 'd9b382'
    m.box(4, 0, 0, 12, 3, 3, '3a3d44')
    for x in range(-2, 18):
        for y in range(3, 20):
            r = math.hypot(x + .5 - 8, y + .5 - 9)
            if y >= 5 and r <= 9.5:
                col = 'c0392b' if r < 6.2 else ('f39c12' if r < 8 else 'f1c40f')
                if int(math.degrees(math.atan2(y + .5 - 9, x + .5 - 8)) // 18) % 2 == 0:
                    col = {'c0392b': 'a93226', 'f39c12': 'e08e0b', 'f1c40f': 'e0b50d'}[col]
                m.set(x, y, 4, col); m.set(x, y, 3, col)
    m.ell(8, 7, 9, 5.2, 6.2, 4.8, B)
    m.paint(lambda x, y, z, c: 'a8743a' if c == B and 6 <= x <= 9 and y <= 9 and z >= 12 else None)
    m.box(3, 5, 7, 4, 10, 11, '6f4520'); m.box(12, 5, 7, 13, 10, 11, '6f4520')
    m.box(7, 12, 10, 9, 16, 12, T); m.box(6, 15, 9, 10, 19, 13, T)
    m.set(6, 17, 12, BLACK); m.set(9, 17, 12, BLACK)
    m.box(7, 15, 13, 9, 17, 14, 'f6d32d')
    m.set(8, 14, 13, RED); m.set(8, 13, 13, RED); m.set(8, 15, 14, RED); m.set(8, 14, 14, RED)
    m.box(5, 19, 8, 11, 20, 14, BLACK); m.box(6, 20, 9, 10, 23, 13, BLACK)
    m.set(7, 20, 12, YEL); m.set(8, 20, 12, YEL)
    m.box(5, 0, 10, 7, 1, 14, ORANGE); m.box(9, 0, 10, 11, 1, 14, ORANGE)
    return m


def ghost():
    m = M()
    m.cyl(8, 8, 5.2, 0, 17, W)
    m.ell(8, 17, 8, 5.2, 7, 5.2, W)
    m.paint(lambda x, y, z, c: None)
    for k in list(m.v):
        x, y, z = k
        if y < 2 and (x + z) % 4 < 2:
            del m.v[k]
    m.box(1, 12, 7, 4, 15, 9, W); m.box(12, 12, 7, 15, 15, 9, W)
    m.box(0, 14, 7, 2, 17, 9, W); m.box(14, 14, 7, 16, 17, 9, W)
    for y in (16, 17, 18):
        m.decal(6, y, BLACK); m.decal(9, y, BLACK)
    for x, y in ((7, 12), (8, 12), (7, 13), (8, 13), (7, 11), (8, 11)):
        m.decal(x, y, BLACK)
    return m


# ---------------------------------------------------------------- things that do stuff
def owl():
    m = M(); B = '8a6b4a'; L = 'd3bb94'
    m.cyl(8, 8, 4.2, 0, 13, B)
    m.box(4, 13, 7, 6, 15, 9, B); m.box(10, 13, 7, 12, 15, 9, B)
    m.paint(lambda x, y, z, c: '6f5439' if c == B and (y >= 12 or hsh(x, y, z, 'o') > .8) else None)
    for x in (6, 7, 8, 9):
        for y in range(1, 6):
            m.decal(x, y, L if (x + y) % 3 else 'b89b70')
    for x in (5, 6, 9, 10):
        for y in (8, 9, 10):
            m.decal(x, y, 'f6d32d')
    m.decal(6, 9, BLACK); m.decal(9, 9, BLACK)
    z = m.front(7, 8); m.set(7, 8, z + 1, ORANGE); m.set(8, 8, z + 1, ORANGE); m.set(7, 7, z + 1, ORANGE); m.set(8, 7, z + 1, ORANGE)
    m.box(5, 0, 12, 7, 1, 14, ORANGE); m.box(9, 0, 12, 11, 1, 14, ORANGE)
    return m


def hook(m, top=27):
    m.box(2, 0, 8, 3, top, 9, IRON)
    m.box(2, top, 8, 9, top + 1, 9, IRON)
    m.box(1, 0, 7, 4, 1, 10, IRON)
    m.set(8, top - 1, 8, IRON)
    return m


def zapper():
    m = M(); hook(m, 27)
    m.set(8, 25, 8, IRON); m.set(8, 24, 8, IRON)
    m.box(5, 22, 5, 11, 24, 11, IRON); m.box(6, 24, 6, 10, 25, 10, IRON)
    m.box(6, 13, 6, 10, 22, 10, '!8f7bff')
    m.box(7, 13, 7, 9, 22, 9, '!e9e4ff')
    for x in (5, 10):
        for z in (5, 10):
            m.box(x, 13, z, x + 1, 22, z + 1, IRON)
    for y in (16, 19):
        for x in range(5, 11):
            for z in range(5, 11):
                if x in (5, 10) or z in (5, 10):
                    m.set(x, y, z, IRON)
    m.box(5, 12, 5, 11, 13, 11, IRON); m.box(4, 11, 4, 12, 12, 12, '3a3a41')
    for x, z in ((11, 13), (6, 14), (13, 9)):
        m.set(x, 0, z, BLACK)
    return m


def whirligig():
    """An eight-petal daisy spinner: straight petals only, no hooked arms."""
    m = M()
    m.box(7, 0, 7, 9, 15, 9, WOOD)
    m.box(7, 14, 9, 9, 16, 10, '8a8f96')
    Z = 10
    m.box(7, 16, Z, 9, 22, Z + 1, 'e23b3b')           # up
    m.box(9, 14, Z, 15, 16, Z + 1, 'f6d32d')          # right
    m.box(7, 8, Z, 9, 14, Z + 1, '2bb3b1')            # down
    m.box(1, 14, Z, 7, 16, Z + 1, '7b3fb5')           # left
    for i in range(3):
        m.box(9 + i, 16 + i, Z, 11 + i, 18 + i, Z + 1, 'f08a1c')   # up-right
        m.box(9 + i, 12 - i, Z, 11 + i, 14 - i, Z + 1, '3bb54a')   # down-right
        m.box(5 - i, 12 - i, Z, 7 - i, 14 - i, Z + 1, '2f7de1')    # down-left
        m.box(5 - i, 16 + i, Z, 7 - i, 18 + i, Z + 1, 'f277a6')    # up-left
    m.box(7, 14, Z, 9, 16, Z + 1, 'f6f5ef'); m.box(7, 14, Z + 1, 9, 16, Z + 2, '8a8f96')
    return m


def chimes():
    m = M(); hook(m, 27); S = 'c9ced6'
    m.set(8, 25, 8, '9aa0a6')
    m.cyl(8, 8, 3.6, 24, 25, '8b5a2b')
    for (x, z, L) in ((5, 8, 9), (7, 5, 11), (10, 6, 8), (11, 9, 12), (8, 11, 10), (5, 10, 7)):
        m.box(x, 24 - L, z, x + 1, 24, z + 1, S)
    for y in range(8, 24):
        m.set(8, y, 8, '6f747b')
    m.box(7, 15, 7, 9, 16, 9, '8b5a2b')
    m.box(7, 5, 8, 10, 8, 9, '8b5a2b')
    return m


def gazing_ball():
    m = M(); ST = 'aaa9a2'
    m.box(4, 0, 4, 12, 2, 12, ST); m.cyl(8, 8, 2.2, 2, 9, 'bdbcb4'); m.box(5, 9, 5, 11, 10, 11, ST)
    pal = ['3a5bd9', '4b3fd0', '2f86d6', '3a5bd9']
    m.ell(8, 14.2, 8, 4.2, 4.2, 4.2, 'q')
    m.paint(lambda x, y, z, c: pal[int(hsh(x // 2, y // 2, z // 2, 'q') * 3.999)] if c == 'q' else None)
    for x, y, zz in ((6, 16, 10), (6, 17, 9), (7, 17, 10), (9, 12, 11)):
        z = m.front(x, y)
        if z is not None:
            m.set(x, y, z, 'dfe7ff')
    m.set(7, 18, 9, 'ffffff'); m.set(6, 18, 9, 'dfe7ff')
    return m


def deer():
    m = M(); B = 'a8713d'; L = 'd9b98a'; A = 'e8dcc0'
    for x, z in ((6, 3), (9, 3), (6, 11), (9, 11)):
        m.box(x, 0, z, x + 1, 7, z + 1, B); m.set(x, 0, z, '2b1d12')
    m.box(6, 7, 3, 10, 12, 12, B)
    m.box(6, 7, 4, 10, 8, 11, L)
    m.box(7, 11, 10, 9, 16, 13, B)
    m.box(6, 15, 10, 10, 19, 14, B); m.box(7, 15, 14, 9, 17, 15, L)
    m.set(7, 16, 15, BLACK); m.set(8, 16, 15, BLACK)
    m.set(6, 17, 13, BLACK); m.set(9, 17, 13, BLACK)
    m.box(5, 18, 10, 6, 20, 11, B); m.box(10, 18, 10, 11, 20, 11, B)
    for x, dx in ((6, -1), (9, 1)):
        m.set(x, 19, 11, A); m.set(x, 20, 11, A); m.set(x, 21, 11, A); m.set(x + dx, 21, 11, A); m.set(x + dx, 22, 11, A)
        m.set(x, 22, 12, A)
    m.box(7, 10, 2, 9, 12, 3, 'ffffff')
    for y, z in ((10, 5), (9, 7), (10, 9), (8, 5), (9, 10)):
        m.set(9, y, z, 'f6f5ef')
    for x, z in ((7, 6), (8, 8), (6, 9), (8, 4)):
        m.set(x, 11, z, 'f6f5ef')
    return m


MODELS = {
    'toilet-planter': (toilet, 16, 16, 24),
    'tire-plain': (tire_plain, 16, 16, 24),
    'tire-painted': (tire_painted, 16, 16, 24),
    'tire-stack': (tire_stack, 16, 16, 24),
    'minecart-blocks': (minecart, 16, 16, 24),
    'recliner': (recliner, 16, 16, 24),
    'couch': (couch, 32, 16, 24),
    'cutout-gardener': (cutout_gardener, 16, 16, 24),
    'cutout-cow': (cutout_cow, 16, 16, 24),
    'sign-cat': (sign_cat, 16, 16, 24),
    'sign-heart': (sign_heart, 16, 16, 24),
    'sign-crossing': (sign_crossing, 16, 16, 24),
    'fence-lights': (fence_lights, 32, 16, 24),
    'snowman-up': (snowman, 16, 16, 34),
    'snowman-flat': (snowman_flat, 16, 16, 34),
    'turkey': (turkey, 16, 16, 34),
    'ghost': (ghost, 16, 16, 34),
    'owl': (owl, 16, 16, 34),
    'zapper': (zapper, 16, 16, 34),
    'whirligig': (whirligig, 16, 16, 34),
    'chimes': (chimes, 16, 16, 34),
    'gazing-ball': (gazing_ball, 16, 16, 34),
    'deer': (deer, 16, 16, 34),
}
