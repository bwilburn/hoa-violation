# HOA Violation

A NeoForge mod for **Minecraft 1.21.1 / NeoForge 21.1.266+** (the Wilburn Vanilla+ server): tacky lawn decorations,
and an opt-in homeowners association that writes you up for them.
It goes on the **server and every client**: it adds blocks, items and two entities, so a client without it can't join.

Decorations sit on any block you could stand on and face you when placed, in 16 directions like a standing sign.

## Decorations

| Thing | What it does |
|---|---|
| **Porch Goose** | Right-click with an outfit to dress it; the old outfit pops off. Sneak + empty hand undresses it. Empty hand: honk. Outfits: rain slicker, Santa suit, witch, bunny, pilgrim, superhero, graduate, beach day, or a carved pumpkin. The **Seasonal Wardrobe** makes it change its own outfit by the real month (Santa in December). |
| **Lawn Flamingo** | Empty hand switches between the two poses. Any dye recolours it (a broken one drops as a plain pink flamingo). **Flamingo Flock** places three at once, each turned its own way. |
| **Gnomes** (fishing, wheelbarrow, napping, lantern) | When no player is looking at one, it turns to face the nearest player within 12 blocks. The lantern gnome gives light. About one village chest in five has a gnome in it. |
| **Toilet Planter** | Right-click with a flower, sapling, mushroom, cactus, fern or similar to plant it. Empty hand flushes. Sneak + empty hand takes the plant out. |
| **Tire Planter** | Right-click with another tire to stack up to three, with a dye to paint the top tire, with a plant to plant it. Sneak + empty hand takes the plant out, then the top tire off. |
| **Recliner**, **Lawn Couch** | Right-click to sit. The couch is two blocks wide and seats two. |
| **Minecart on Blocks**, **Plywood Gardener / Cow**, **yard signs**, **Gazing Ball** | Just decoration. |
| **Year-Round Christmas Lights** | Hang on the side of the block behind them; on a fence, wall or bars they sit back against the rails. They give light. |
| **Inflatable Snowman / Turkey / Ghost** | Inflated from dusk to dawn, a heap on the lawn by day. |
| **Plastic Owl** | Phantoms won't go after a player within 16 blocks of one. |
| **Bug Zapper** | Lit from dusk to dawn. While lit, kills silverfish, endermites and angry Piñata Party bees within 4 blocks. |
| **Whirligig**, **Wind Chimes** | Follow the weather: calm, rain, thunderstorm. |
| **Plastic Deer** | Wild wolves within 12 blocks creep up on it, whine, and leave it alone for two minutes. |

## The HOA (opt-in)

- Place a **Mailbox** to join. It claims a lot: 16 blocks in every direction, from 6 below the mailbox to 12 above. Break it to leave.
- Every decoration on the lot adds **tackiness**: flamingo, gnome, sign, cutout, owl, whirligig, chimes, gazing ball 1; goose, tire planter, zapper, deer 2; inflatable, recliner 3; toilet planter 4; couch, minecart on blocks 5; lights 1 per four, at most 5.
- **Grass grows** on the lot's turf: bare, then short grass, then tall grass, about 3 in-game days per stage. The **Push Mower** cuts it in a 3x3 as you walk with it in hand (so do shears, and sheep).
- At dawn the lot is inspected. Tackiness of 20 or more, or more than a quarter of the lawn in tall grass, gets a **notice**. The inspector walks over, sighs, writes it up, and nails it outside the nearest door (within 10 blocks of the mailbox); with no door it goes in the mailbox. Either way the mailbox flag goes up. Notices are the only penalty.
- Right-click a nailed notice to take it; use the item to read it. Right-click the mailbox for the lot's score and any notices inside.
- Advancements: Curb Appeal, Flock Together, Best Dressed, Lawn Enforcement, Three Strikes.

## Sounds

All synthesised by `tools/gen_sounds.py`. Background loops (blower fans on inflated inflatables, zapper buzz, light hum,
whirligig tick) are client-side, fade out within 8 blocks or less, follow the Blocks volume slider, and each player can switch
them off with `backgroundLoops = false` in `config/hoaviolation-client.toml`.

## Server settings

`world/serverconfig/hoaviolation-server.toml`, created on first start and synced to clients.

| Setting | Default |
|---|---|
| `hoa.enabled` | `true` |
| `hoa.lotRadius` | `16` |
| `hoa.tackinessLimit` | `20` |
| `hoa.inspectorVisits` | `true` (false = notices just appear) |
| `hoa.grassGrows` | `true` |
| `hoa.grassDaysPerStage` | `3.0` |
| `hoa.overgrownPercent` | `25` |
| `effects.inflatablesDeflateByDay` | `true` |
| `effects.gnomesTurn` | `true` |
| `effects.owlRange` | `16` (0 = off) |
| `effects.zapperRange` | `4` (0 = off) |
| `effects.deerFoolsWolves` | `true` |
| `effects.weatherEffects` | `true` |

## Building

GitHub Actions builds every push, runs the server game tests and boots the client headless.
The jar lands on the `dist` branch and each run's results on the `ci` branch.
Locally: JDK 21, then `./gradlew build` → `build/libs/hoaviolation-1.0.0.jar`.

Everything under `src/main/resources` except the test arena is generated; don't edit it by hand.
- `tools/gen_assets.py` (Pillow): block models, textures, blockstates, item icons, recipes, loot tables, advancements, language.
  The models are voxel models written in Python (`tools/models_*.py`), 1 voxel = 1/16 block, the same ones the mockups were drawn from.
- `tools/gen_sounds.py` (numpy, scipy, ffmpeg): the sounds.
- `tools/make_arena.py` (nbtlib): the game-test arena.
