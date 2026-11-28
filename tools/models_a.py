"""Goose + outfits, flamingos, gnomes."""
import math, random
from vox import M, hsh

W = 'f6f5ef'; WING = 'e3e2d9'; ORANGE = 'f08a1c'; BLACK = '1c1c20'; YEL = 'f2c230'
RED = 'c62828'


# ---------------------------------------------------------------- goose
def goose():
    m = M()
    m.ell(8, 6.5, 7.5, 3.3, 3.8, 4.5, W)             # body  x5..10  y3..9  z3..11
    m.box(7, 8, 2, 9, 10, 4, W); m.box(7, 9, 1, 9, 11, 2, W)  # tail
    m.box(7, 9, 9, 9, 17, 11, W)                     # neck
    m.box(6, 16, 8, 10, 20, 12, W)                   # head  x6..9  y16..19  z8..11
    m.box(7, 16, 12, 9, 18, 14, ORANGE)              # beak
    m.set(6, 18, 11, BLACK); m.set(9, 18, 11, BLACK) # eyes
    m.box(6, 0, 7, 7, 3, 8, ORANGE); m.box(9, 0, 7, 10, 3, 8, ORANGE)
    m.box(5, 0, 8, 8, 1, 11, ORANGE); m.box(9, 0, 8, 12, 1, 11, ORANGE)
    m.clr(8, 0, 8, 9, 1, 11); m.clr(11, 0, 8, 12, 1, 11)
    m.paint(lambda x, y, z, c: WING if c == W and x in (5, 10) and 5 <= y <= 8 and 5 <= z <= 10 else None)
    return m


def coat(m, c, ylo=3, yhi=9, pat=None):
    def f(x, y, z, col):
        if col in (W, WING) and ylo <= y <= yhi and z <= 11 and not (y >= 9 and 9 <= z <= 10 and 7 <= x <= 8):
            return pat(x, y, z) if pat else c
    return m.paint(f)


def collar(m, c, y=9):
    m.box(6, y, 8, 10, y + 1, 12, c, only_empty=True)
    return m


def g_rain():
    m = goose(); Y = 'f5cf2e'
    coat(m, Y); collar(m, Y)
    m.box(5, 20, 6, 11, 21, 13, Y); m.box(6, 21, 8, 10, 23, 12, Y)
    m.box(5, 0, 8, 8, 2, 11, '2f9e44'); m.box(9, 0, 8, 12, 2, 11, '2f9e44')   # wellies
    m.clr(8, 0, 8, 9, 2, 11); m.clr(11, 0, 8, 12, 2, 11)
    m.box(6, 0, 7, 7, 3, 8, '2f9e44'); m.box(9, 0, 7, 10, 3, 8, '2f9e44')
    return m


def g_santa():
    m = goose()
    coat(m, RED); collar(m, 'ffffff')
    m.paint(lambda x, y, z, c: 'ffffff' if c == RED and y <= 3 else ('26262b' if c == RED and y == 6 else None))
    m.decal(7, 6, YEL); m.decal(8, 6, YEL)
    m.box(5, 20, 7, 11, 21, 13, 'ffffff'); m.box(6, 21, 8, 10, 23, 12, RED)
    m.box(7, 23, 7, 9, 25, 11, RED); m.box(7, 25, 6, 9, 26, 9, RED)
    m.box(7, 25, 4, 9, 27, 6, 'ffffff')
    return m


def g_witch():
    m = goose(); K = '2a2a33'; P = '7b3fb5'
    coat(m, K); collar(m, P)
    m.box(4, 20, 6, 12, 21, 14, K); m.box(6, 21, 8, 10, 22, 12, P)
    m.box(6, 22, 8, 10, 24, 12, K); m.box(7, 24, 9, 9, 27, 11, K); m.box(7, 27, 8, 8, 29, 10, K)
    m.set(7, 21, 11, YEL); m.set(8, 21, 11, YEL)
    return m


def g_bunny():
    m = goose(); PK = 'f4a6c0'
    coat(m, 'cdbcf0', ylo=3, yhi=8)
    m.box(6, 20, 9, 7, 27, 11, W); m.box(9, 20, 9, 10, 27, 11, W)
    for y in range(21, 26):
        m.set(6, y, 10, PK); m.set(9, y, 10, PK)
    m.box(6, 10, 11, 10, 12, 12, 'e8478b'); m.clr(7, 10, 11, 9, 11, 12)
    m.box(7, 7, 0, 9, 10, 2, 'ffffff')
    return m


def g_pilgrim():
    m = goose(); K = '26262b'
    coat(m, K)
    m.box(5, 9, 7, 11, 10, 13, 'ffffff', only_empty=True)
    m.box(5, 20, 7, 11, 21, 13, K); m.box(6, 21, 8, 10, 25, 12, K)
    m.box(6, 21, 8, 10, 22, 12, '6b4a2b'); m.set(7, 21, 11, YEL); m.set(8, 21, 11, YEL)
    return m


def g_hero():
    m = goose(); B = '2456c9'; R = 'd32f2f'
    coat(m, B)
    for x in (7, 8):
        for y in (6, 7):
            m.decal(x, y, YEL)
    m.paint(lambda x, y, z, c: '1b2a6b' if y == 18 and c == W else None)
    m.set(6, 18, 11, 'ffffff'); m.set(9, 18, 11, 'ffffff')
    for i in range(9):                               # cape streaming up and back
        m.box(5, 10 + i // 3, 8 - i, 11, 11 + i // 3, 9 - i, R)
    m.box(6, 9, 8, 10, 10, 12, R, only_empty=True)
    return m


def g_grad():
    m = goose(); K = '1f1f25'
    coat(m, K); collar(m, 'c9a227')
    m.box(6, 20, 8, 10, 21, 12, K); m.box(5, 21, 7, 11, 22, 13, '2b2b33')
    m.set(8, 22, 10, YEL)
    m.set(10, 22, 12, YEL)
    for y in (21, 20, 19, 18):
        m.set(11, y, 13, YEL)
    return m


def g_beach():
    m = goose()
    pal = ['19a3a3', '19a3a3', '19a3a3', 'ff5fa2', 'ffd23f']
    coat(m, None, pat=lambda x, y, z: pal[int(hsh(x, y, z, 'b') * 4.999)])
    for x in range(6, 10):
        m.set(x, 18, 11, BLACK)
    m.set(9, 18, 10, BLACK)
    lei = ['ff5fa2', 'ffd23f', 'ff8c42', 'ffffff']
    for x in range(6, 10):
        for z in range(8, 12):
            if (x, 10, z) not in m.v:
                m.set(x, 10, z, lei[(x + z) % 4])
            if (x, 9, z) not in m.v:
                m.set(x, 9, z, lei[(x + z + 2) % 4])
    m.box(5, 20, 7, 11, 21, 13, 'e3c98a'); m.box(4, 20, 8, 12, 21, 12, 'e3c98a')   # straw hat
    m.box(6, 21, 8, 10, 22, 12, 'e3c98a'); m.box(6, 21, 8, 10, 22, 12, 'd9534f')
    m.box(6, 22, 8, 10, 23, 12, 'e3c98a')
    return m


def g_pumpkin():
    m = goose(); O = 'e07b18'; D = '3a1d05'
    m.clr(7, 16, 12, 9, 18, 14)
    m.box(5, 15, 7, 11, 21, 13, O)
    m.paint(lambda x, y, z, c: 'c96a12' if c == O and x in (5, 7, 8, 10) and z == 12 else None)
    for x, y in ((6, 19), (9, 19), (6, 18), (9, 18), (6, 16), (7, 16), (8, 16), (9, 16), (7, 17), (8, 17)):
        m.set(x, y, 12, D)
    m.set(7, 16, 12, 'f6d32d')
    m.box(7, 21, 9, 9, 23, 11, '4f7d2a')
    return m


def g_leather():
    """A leather cap. Its two colours are placeholders that the game tints with the helmet's dye."""
    m = goose(); C = 'fffffa'; S = 'e9e9e4'
    m.box(5, 19, 7, 11, 20, 13, C)                      # band, pulled over the top of the head
    m.box(6, 20, 8, 10, 22, 12, C)                      # crown
    m.box(7, 22, 9, 9, 23, 11, S)                       # button
    m.box(5, 17, 9, 6, 19, 11, S); m.box(10, 17, 9, 11, 19, 11, S)   # ear flaps
    return m


def g_banner():
    """A gold clasp at the throat. The banner cape is drawn by the game from the banner's own patterns."""
    m = goose()
    m.set(7, 10, 11, 'c9a227'); m.set(8, 10, 11, 'c9a227')
    return m


# ---------------------------------------------------------------- flamingo
def flamingo(pose='up', c='f277a6', dark='d9588c'):
    m = M(); LEG = '3b3b40'
    m.box(7, 0, 6, 8, 8, 7, LEG); m.box(8, 0, 8, 9, 8, 9, LEG)
    m.ell(8, 10, 7, 2.3, 2.3, 4.2, c)              # x6..9 y8..12 z3..10
    m.box(7, 10, 1, 9, 12, 3, dark); m.box(7, 11, 0, 9, 12, 1, dark)
    m.paint(lambda x, y, z, col: dark if col == c and x in (6, 9) and 9 <= y <= 11 and 4 <= z <= 8 else None)
    PALE = 'f6ead2'
    if pose == 'up':
        m.box(7, 11, 10, 9, 16, 11, c); m.box(7, 15, 9, 9, 19, 10, c); m.box(7, 18, 10, 9, 22, 11, c)
        m.box(7, 21, 10, 9, 23, 13, c)
        m.box(7, 20, 13, 9, 22, 14, PALE); m.box(7, 19, 13, 9, 20, 15, BLACK); m.box(7, 20, 14, 9, 21, 15, BLACK)
        m.set(8, 22, 11, BLACK)
    else:
        m.box(7, 11, 10, 9, 12, 14, c); m.box(7, 5, 13, 9, 12, 14, c)
        m.box(7, 3, 12, 9, 5, 15, c)
        m.box(7, 1, 14, 9, 3, 15, PALE); m.box(7, 0, 14, 9, 1, 16, BLACK)
        m.set(8, 4, 13, BLACK)
    return m


def flock():
    m = M()
    m.add(flamingo('up').rot(3), 12, 0, 0)
    m.add(flamingo('up'), 0, 0, 10)
    m.add(flamingo('down').rot(1), 14, 0, 14)
    return m


# ---------------------------------------------------------------- gnomes
SK = 'f0c29a'; BOOT = '4a2f1c'; BEARD = 'f3f1ea'; PANTS = '3d6b35'


def gnome(coatc='2f62c4', hat='d02a2a', left_arm=True, right_arm=True):
    m = M()
    m.box(5, 0, 6, 8, 2, 12, BOOT); m.box(8, 0, 6, 11, 2, 12, BOOT)
    m.box(5, 2, 6, 11, 3, 11, PANTS)
    m.box(5, 3, 6, 11, 8, 11, coatc)
    m.box(5, 3, 6, 11, 4, 11, '222226')
    m.box(6, 8, 6, 10, 12, 11, SK)
    m.set(6, 10, 10, BLACK); m.set(9, 10, 10, BLACK)
    m.box(6, 5, 11, 10, 10, 12, BEARD); m.clr(6, 5, 11, 7, 6, 12); m.clr(9, 5, 11, 10, 6, 12)
    m.box(5, 7, 8, 6, 10, 11, BEARD); m.box(10, 7, 8, 11, 10, 11, BEARD)
    m.set(7, 9, 12, 'e39a7b'); m.set(8, 9, 12, 'e39a7b')
    m.set(7, 3, 11, YEL); m.set(8, 3, 11, YEL)
    m.box(5, 11, 5, 11, 12, 12, hat); m.box(6, 12, 6, 10, 14, 11, hat)
    m.box(7, 14, 7, 9, 17, 10, hat); m.box(7, 17, 7, 9, 19, 9, hat); m.box(7, 19, 6, 9, 20, 8, hat)
    if left_arm:
        m.box(4, 4, 7, 5, 8, 10, coatc); m.box(4, 3, 8, 5, 4, 10, SK)
    if right_arm:
        m.box(11, 4, 7, 12, 8, 10, coatc); m.box(11, 3, 8, 12, 4, 10, SK)
    return m


def gnome_fishing():
    m = gnome(coatc='2f62c4', hat='d02a2a', left_arm=False)
    m.box(4, 5, 8, 5, 8, 10, '2f62c4'); m.box(4, 5, 10, 5, 7, 13, '2f62c4'); m.box(4, 5, 13, 5, 7, 14, SK)
    for i in range(9):
        m.set(4, 7 + i, 13 + i // 4, '8b5a2b')
    for y in range(3, 15):
        m.set(4, y, 15, 'dcdcdc')
    m.set(4, 2, 15, 'ffffff'); m.set(4, 1, 15, 'e02b2b'); m.set(4, 0, 15, 'e02b2b')
    return m


def gnome_barrow():
    m = M()
    g = gnome(coatc='c0392b', hat='2e7d32', left_arm=False, right_arm=False)
    m.add(g, 0, 0, -5)
    for x in (4, 11):
        m.box(x, 5, 2, x + 1, 8, 4, 'c0392b')             # shoulders
        m.box(x, 5, 4, x + 1, 6, 9, '8b5a2b')             # handles
        m.set(x, 5, 4, SK)
    G = '4f8a3c'
    m.box(4, 3, 9, 12, 7, 15, G); m.clr(5, 5, 10, 11, 7, 14)
    m.box(5, 5, 10, 11, 6, 14, '5a3b22')
    m.box(4, 0, 9, 5, 3, 10, '6f747b'); m.box(11, 0, 9, 12, 3, 10, '6f747b')
    m.box(7, 0, 13, 9, 4, 16, '2a2a2e'); m.set(8, 2, 14, 'b9bdc2'); m.set(8, 1, 14, 'b9bdc2')
    for (x, z, col, h) in ((6, 11, 'e23b3b', 2), (9, 12, 'f6d32d', 3), (7, 13, 'f277a6', 2), (9, 10, 'ffffff', 2), (6, 13, 'f08a1c', 1)):
        for y in range(6, 6 + h):
            m.set(x, y, z, '3f8a2e')
        m.set(x, 6 + h, z, col)
    return m


def gnome_nap():
    m = M(); C = '6a3fb0'; H = 'e2a400'
    m.box(5, 0, 7, 11, 2, 12, PANTS)                       # legs out front
    m.box(5, 0, 12, 8, 3, 14, BOOT); m.box(8, 0, 12, 11, 3, 14, BOOT)
    m.box(5, 2, 4, 11, 7, 9, C)                            # torso leaning back
    m.box(5, 2, 4, 11, 3, 9, '222226')
    m.box(4, 3, 5, 5, 6, 10, C); m.box(11, 3, 5, 12, 6, 10, C)
    m.box(6, 3, 9, 10, 4, 10, SK)                          # hands on belly
    m.box(6, 7, 4, 10, 11, 9, SK)                          # head
    m.box(6, 4, 9, 10, 9, 10, BEARD); m.clr(6, 4, 9, 7, 5, 10); m.clr(9, 4, 9, 10, 5, 10)
    m.set(7, 8, 10, 'e39a7b'); m.set(8, 8, 10, 'e39a7b')
    m.box(5, 9, 3, 11, 10, 11, H)                          # brim pulled over the eyes
    m.box(6, 10, 4, 10, 12, 9, H); m.box(7, 12, 5, 9, 14, 8, H); m.box(7, 13, 8, 9, 14, 11, H)
    m.box(7, 11, 11, 9, 13, 12, H)                         # tip flopped forward
    return m


def gnome_lantern():
    m = gnome(coatc='2e7d32', hat='1f5fd1', right_arm=False)
    m.box(11, 6, 7, 14, 7, 10, '2e7d32'); m.box(14, 6, 8, 15, 7, 9, SK)
    m.set(14, 5, 8, '2b2b30')
    m.box(13, 0, 7, 16, 1, 10, '2b2b30'); m.box(13, 1, 7, 16, 4, 10, '!ffd95a'); m.box(13, 4, 7, 16, 5, 10, '2b2b30')
    for x in (13, 15):
        for z in (7, 9):
            m.box(x, 1, z, x + 1, 4, z + 1, '2b2b30')
    return m


MODELS = {
    'goose-bare': (goose, 16, 16, 30),
    'goose-rain': (g_rain, 16, 16, 30),
    'goose-santa': (g_santa, 16, 16, 30),
    'goose-witch': (g_witch, 16, 16, 30),
    'goose-bunny': (g_bunny, 16, 16, 30),
    'goose-pilgrim': (g_pilgrim, 16, 16, 30),
    'goose-hero': (g_hero, 16, 16, 30),
    'goose-grad': (g_grad, 16, 16, 30),
    'goose-beach': (g_beach, 16, 16, 30),
    'goose-pumpkin': (g_pumpkin, 16, 16, 30),
    'flamingo-up': (lambda: flamingo('up'), 16, 16, 24),
    'flamingo-down': (lambda: flamingo('down'), 16, 16, 24),
    'flamingo-lime': (lambda: flamingo('up', '8bd63f', '6fb82c'), 16, 16, 24),
    'flamingo-flock': (flock, 32, 32, 24),
    'gnome-fishing': (gnome_fishing, 16, 16, 24),
    'gnome-barrow': (gnome_barrow, 16, 16, 24),
    'gnome-nap': (gnome_nap, 16, 16, 24),
    'gnome-lantern': (gnome_lantern, 16, 16, 24),
}
