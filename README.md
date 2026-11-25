# HOA Violation

A NeoForge mod for **Minecraft 1.21.1 / NeoForge 21.1.266+** (the Wilburn Vanilla+ server): tacky lawn decorations,
and an opt-in homeowners association that writes you up for them. It goes on the **server and every client**.

Everything in `src/main/resources` except `META-INF` is generated: models, textures, recipes and language by
`tools/gen_assets.py`, sounds by `tools/gen_sounds.py`, the test arena by `tools/make_arena.py`.
The models are voxel models written in Python (`tools/models_*.py`); 1 voxel is 1/16 of a block.

GitHub Actions builds every push, runs the server game tests and boots the client headless.
The jar lands on the `dist` branch and each run's results on the `ci` branch.
