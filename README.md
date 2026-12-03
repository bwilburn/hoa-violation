# HOA Violation

A NeoForge mod for **Minecraft 1.21.1 / NeoForge 21.1.266+** (the Wilburn Vanilla+ server): tacky lawn decorations,
and an opt-in homeowners association that writes you up for them.
It goes on the **server and every client**: it adds blocks, items and two entities, so a client without it can't join.

Decorations sit on any block you could stand on and face you when placed, squared up with the block grid. Sneak while placing one to set it at an angle instead (16 directions, like a standing sign). A flamingo flock still lands every which way.

## Decorations

| Thing | What it does |
|---|---|
| **Porch Goose** | Right-click with an outfit to dress it; the old outfit pops off. Sneak + empty hand undresses it. Empty hand: honk. Outfits: rain slicker, Santa suit, witch, bunny, pilgrim, superhero, graduate, beach day; vanilla items work too: a carved pumpkin, a **leather cap** (drawn in its dye colour) and a **banner**, worn as a cape in its own patterns. The goose keeps the exact item, so it comes back off as it went on. Dressing it in what it already wears does nothing. The **Seasonal Wardrobe** goes on the same way (right-click the goose with it) and makes the goose change its own outfit by the real month: Santa suit in December, rain slicker in January and February, bunny in March and April, graduation gown in May and June, beach shirt in July and August, superhero in September, witch in October, pilgrim in November. Its tooltip names this month's outfit, and using it on anything but a goose says where it goes. |
| **Lawn Flamingo** | Empty hand switches between the two poses. Any dye recolours it (a broken one drops as a plain pink flamingo). **Flamingo Flock** places three at once, each turned its own way. |
| **Gnomes** (fishing, wheelbarrow, napping, lantern) | When no player could have it on screen (within about 75 degrees of where they look), it turns to face the nearest player within 12 blocks. The lantern gnome gives as much light as a torch. About one village chest in five has a gnome in it. |
| **Toilet Planter** | Right-click with a flower, sapling, mushroom, cactus, fern or similar to plant it. Empty hand flushes. Sneak + empty hand takes the plant out. |
| **Tire Planter** | Right-click with another tire to stack up to three, with a dye to paint the top tire, with a plant to plant it. Sneak + empty hand takes the plant out, then the top tire off. |
| **Recliner**, **Lawn Couch** | Right-click to sit; you get up on top of the seat. The couch is two blocks wide and seats two. Break the chair and you're standing. |
| **Minecart on Blocks**, **Plywood Gardener / Cow**, **yard signs**, **Gazing Ball** | Just decoration. |
| **Year-Round Christmas Lights** | Hang on the side of the block behind them; on a fence, wall or bars they sit back against the rails. They give light. |
| **Inflatable Snowman / Turkey / Ghost** | Inflated from dusk to dawn, a heap on the lawn by day. The ghost wobbles from side to side in the rain. |
| **Plastic Owl** | Phantoms won't go after a player within 16 blocks of one, and one already diving at them gives up. |
| **Bug Zapper** | Lit from dusk to dawn. While lit, kills silverfish, endermites and angry Piñata Party bees within 4 blocks. |
| **Whirligig**, **Wind Chimes** | Follow the weather: calm, rain, thunderstorm. |
| **Plastic Deer** | Wild wolves within 12 blocks creep up on it, whine, and leave it alone for two minutes. |

## The HOA (opt-in)

- Place a **Mailbox** to join. It claims a lot: 16 blocks in every direction, from 6 below the mailbox to 12 above. Break it to leave.
- Every decoration on the lot adds **tackiness**: flamingo, gnome, sign, cutout, owl, whirligig, chimes, gazing ball 1; goose, tire planter, zapper, deer 2; inflatable, recliner 3; toilet planter 4; couch, minecart on blocks 5; lights 1 per four, at most 5. Inflatables count whether up or down: the sheet said "while inflated", but the inspection is at dawn, when they are always down.
- **Grass grows** on the lot's turf: bare, then short grass, then tall grass. It sweeps the whole lot evenly, one column at a time in a scattered order, so a mown lawn is all shaggy after 3 in-game days and all overgrown after 6 (a quarter of it, the violation line, at about 3¾). The **Push Mower** cuts it as you walk with it in your main hand (so do shears, and sheep). You push it with both hands, the mower rolling on the ground a block ahead with its wheels and reel turning and clippings flying back at you; it cuts the 3x3 around the reel. Flying, swimming or riding, you just carry it.
- At dawn the lot is inspected. Tackiness of 20 or more, or more than a quarter of the lawn in tall grass, gets a **notice**. The inspector walks over, sighs, writes it up, and nails it outside the nearest door (within 10 blocks of the mailbox); with no door it goes in the mailbox. Either way the mailbox flag goes up. Notices are the only penalty.
- Right-click a nailed notice to take it down: it opens to be read, and you keep it (use it to read it again). Take the door away and the notice falls off. Right-click the mailbox to take out a waiting notice, or, when it's empty, to see the lot's **tackiness meter**: four bands (tasteful, festive, tacky, glorious) with this lot's score marked, and how overgrown the lawn is. Notices still in a broken mailbox fall out.
- Advancements: Curb Appeal (first decoration), Flock Together (ten flamingos on one lot, to whoever sets the tenth down), Best Dressed (every crafted outfit on a goose), Lawn Enforcement (mow an overgrown lot back under the limit before the inspector comes), Three Strikes (three notices).

- **Trying it out:** an operator can run `/hoa inspect` while standing on a lot to inspect it right away, inspector and all, instead of waiting for dawn. Otherwise sleep through the night, or set the time to the next dawn with `/time set` and a multiple of 24000 (`/time set 24000`, then `48000`, and so on); the inspection comes within about half a minute of dawn, once per in-game day.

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

GitHub Actions builds every push, runs the server game tests, boots the client headless, and runs the **showcase**:
a development-only client class (`showcase/`, left out of the jar) that makes a flat creative world, sets out every
decoration and screenshots it (`./gradlew runShowcase`, into `run-showcase/screenshots`).
The jar lands on the `dist` branch and each run's results, screenshots included, on the `ci` branch.
Locally: JDK 21, then `./gradlew build` → `build/libs/hoaviolation-1.0.0.jar`.

Everything under `src/main/resources` except the test arena is generated; don't edit it by hand.
- `tools/gen_assets.py` (Pillow): block models, textures, blockstates, item icons, recipes, loot tables, advancements, language.
  The models are voxel models written in Python (`tools/models_*.py`), 1 voxel = 1/16 block, the same ones the mockups were drawn from.
- `tools/gen_sounds.py` (numpy, scipy, ffmpeg): the sounds.
- `tools/make_arena.py` (nbtlib): the game-test arena.
