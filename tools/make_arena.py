#!/usr/bin/env python3
"""Writes the game-test arena: a 9x5x9 patch of lawn (grass blocks with air above), open to the sky."""
from pathlib import Path
import nbtlib
from nbtlib.tag import Compound, List, Int, String

SX, SY, SZ = 9, 5, 9
blocks = [Compound({"pos": List[Int]([Int(x), Int(y), Int(z)]), "state": Int(1 if y == 0 else 0)})
          for x in range(SX) for y in range(SY) for z in range(SZ)]
root = Compound({
    "DataVersion": Int(3955),  # Minecraft 1.21.1
    "size": List[Int]([Int(SX), Int(SY), Int(SZ)]),
    "palette": List[Compound]([Compound({"Name": String("minecraft:air")}),
                               Compound({"Name": String("minecraft:grass_block")})]),
    "blocks": List[Compound](blocks),
    "entities": List[Compound]([]),
})
out = Path(__file__).resolve().parent.parent / "src/main/resources/data/hoaviolation/structure/lawn.nbt"
out.parent.mkdir(parents=True, exist_ok=True)
nbtlib.File(root, root_name="").save(out, gzipped=True)
print("wrote", out)
