"""Tiny voxel modeller + 2:1 isometric renderer for the HOA Violation mod mockups.
1 voxel = 1 texture pixel = 1/16 of a block. Models face +z (drawn toward the lower left)."""
import math, zlib
from PIL import Image, ImageDraw


def hx(c):
    c = c.lstrip('!#')
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def hsh(*a):
    return (zlib.crc32(",".join(map(str, a)).encode()) & 0xffff) / 65535.0


class M:
    def __init__(s):
        s.v = {}

    def set(s, x, y, z, c):
        s.v[(x, y, z)] = c
        return s

    def box(s, x0, y0, z0, x1, y1, z1, c, only_empty=False):
        for x in range(x0, x1):
            for y in range(y0, y1):
                for z in range(z0, z1):
                    if only_empty and (x, y, z) in s.v:
                        continue
                    s.v[(x, y, z)] = c
        return s

    def clr(s, x0, y0, z0, x1, y1, z1):
        for x in range(x0, x1):
            for y in range(y0, y1):
                for z in range(z0, z1):
                    s.v.pop((x, y, z), None)
        return s

    def ell(s, cx, cy, cz, rx, ry, rz, c):
        for x in range(math.floor(cx - rx) - 1, math.ceil(cx + rx) + 1):
            for y in range(math.floor(cy - ry) - 1, math.ceil(cy + ry) + 1):
                for z in range(math.floor(cz - rz) - 1, math.ceil(cz + rz) + 1):
                    if ((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy) / ry) ** 2 + ((z + .5 - cz) / rz) ** 2 <= 1:
                        s.v[(x, y, z)] = c
        return s

    def cyl(s, cx, cz, r, y0, y1, c):
        for x in range(math.floor(cx - r) - 1, math.ceil(cx + r) + 1):
            for z in range(math.floor(cz - r) - 1, math.ceil(cz + r) + 1):
                if (x + .5 - cx) ** 2 + (z + .5 - cz) ** 2 <= r * r:
                    for y in range(y0, y1):
                        s.v[(x, y, z)] = c
        return s

    def add(s, o, dx=0, dy=0, dz=0):
        for (x, y, z), c in o.v.items():
            s.v[(x + dx, y + dy, z + dz)] = c
        return s

    def copy(s):
        n = M()
        n.v = dict(s.v)
        return n

    def rot(s, k=1, n=16):
        """Quarter turns about the vertical axis. k=1 turns the front (+z) to face +x."""
        for _ in range(k % 4):
            s.v = {(z, y, n - 1 - x): c for (x, y, z), c in s.v.items()}
        return s

    def paint(s, fn):
        for k, c in list(s.v.items()):
            n = fn(k[0], k[1], k[2], c)
            if n:
                s.v[k] = n
        return s

    def front(s, x, y):
        zs = [k[2] for k in s.v if k[0] == x and k[1] == y]
        return max(zs) if zs else None

    def decal(s, x, y, c):
        """Colour the front-most voxel at (x, y)."""
        z = s.front(x, y)
        if z is not None:
            s.v[(x, y, z)] = c
        return s

    def sdecal(s, y, z, c):
        xs = [k[0] for k in s.v if k[1] == y and k[2] == z]
        if xs:
            s.v[(max(xs), y, z)] = c
        return s

    def sprite(s, rows, pal, x0, ytop, z, thick=1):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in pal:
                    for t in range(thick):
                        s.v[(x0 + i, ytop - j, z - t)] = pal[ch]
        return s


GRASS = ['6aa84f', '5f9e47', '74b257', '67a54c']
DIRT = ['8a5a3a', '7d5034', '94623f']


def ground(m, w=16, d=16):
    for x in range(w):
        for z in range(d):
            m.v[(x, -1, z)] = GRASS[int(hsh(x, z, 'g') * 3.999)]
            for y in range(-4, -1):
                m.v[(x, y, z)] = DIRT[int(hsh(x, y, z, 'd') * 2.999)]
    return m


def render(m, path, w=16, d=16, H=22, u=12, final=0.5, base=True):
    """Draw model m (with a grass base) into a frame sized for a w x d footprint, H voxels tall."""
    m = m.copy()
    g = M()
    if base:
        ground(g, w, d)
    for k, c in g.v.items():
        m.v.setdefault(k, c)
    A, B, C = 2 * u, u, round(2.25 * u)

    def P(x, y, z):
        return ((x - z) * A, (x + z) * B - y * C)

    pad = u
    ox = d * A + pad
    oy = H * C + pad
    W = (w + d) * A + 2 * pad
    Hh = (w + d) * B + (H + 4) * C + 2 * pad
    im = Image.new('RGBA', (W, Hh), (0, 0, 0, 0))
    dr = ImageDraw.Draw(im)
    v = m.v
    for (x, y, z) in sorted(v, key=lambda k: (k[0] + k[1] + k[2], k[1])):
        c = v[(x, y, z)]
        emis = c.startswith('!')
        r, gg, b = hx(c)
        j = 1 + (hsh(x, y, z) - .5) * (0.0 if emis else 0.07)

        def col(f):
            f = 1.0 if emis else f
            return (min(255, int(r * f * j)), min(255, int(gg * f * j)), min(255, int(b * f * j)), 255)

        def poly(pts, f):
            dr.polygon([(ox + px, oy + py) for px, py in pts], fill=col(f))

        if (x, y + 1, z) not in v:
            poly([P(x, y + 1, z), P(x + 1, y + 1, z), P(x + 1, y + 1, z + 1), P(x, y + 1, z + 1)], 1.0)
        if (x, y, z + 1) not in v:
            poly([P(x, y, z + 1), P(x + 1, y, z + 1), P(x + 1, y + 1, z + 1), P(x, y + 1, z + 1)], 0.80)
        if (x + 1, y, z) not in v:
            poly([P(x + 1, y, z), P(x + 1, y, z + 1), P(x + 1, y + 1, z + 1), P(x + 1, y + 1, z)], 0.62)
    if final != 1:
        im = im.convert('RGBa').resize((int(W * final), int(Hh * final)), Image.LANCZOS).convert('RGBA')
    im.save(path, optimize=True)
    return im.size
