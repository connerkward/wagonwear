# Modrinth listing: Wagons and Carts for Icy's Better Horses

Field values for the project and version forms (the upload script reads `publish.json`). Slug recheck 2026-12-15: `GET https://api.modrinth.com/v2/project/wagonwear` returned 404 (free).

## Project
- Title: Wagons and Carts for Icy's Better Horses
- Slug: `wagonwear`
- Summary: Wheel wear for Icy's Better Horses carts and Trotting Wagons wagons, plus a hand-pulled push cart. A worn-out wagon stops until you fit a spare wheel. Never destroys the wagon.
- Project type: mod
- Categories: transportation, game-mechanics
- Environment: client_side required, server_side required
- License: MIT (SPDX `MIT`)
- Source and issues: https://github.com/connerkward/wagonwear (proposed, not created yet), https://github.com/connerkward/wagonwear/issues
- Icon: `publish/icon-512.png`

## Version form
- Version number: `0.5.0`; name `Wagons and Carts for Icy's Better Horses 0.5.0`
- Type: beta
- Loader: NeoForge. Game version: 1.21.1
- File: `tradewind_wagons-1.21.1-neoforge-0.5.0.jar`
- Dependencies: Icy's Better Horses (`icys-better-horses`, project id `XlUm5I57`) required; Trotting Wagons (`trotting-wagons`, `X8CywXiK`) optional; GeckoLib (`geckolib`, `8BmcQJ2H`) optional. Add Improved Horseshoes for Icy as optional once it is published (not on Modrinth as of 2026-12-15).
- Changelog: the 0.5.0 section of `CHANGELOG.md`

## Description (markdown body)

**Wagons and Carts for Icy's Better Horses** adds wheel wear to the carts and wagons of **Icy's Better Horses** and **Trotting Wagons**, plus a hand-pulled push cart. Wagons are never destroyed by wear: they break down, stop dead, and wait for a spare wheel.

**Requires Icy's Better Horses (2.1.0 or newer) on both client and server. Trotting Wagons (21.0.2 or newer) and Improved Horseshoes for Icy are optional. Install this mod on both client and server.**

### How it works
- Wheels wear by distance travelled, scaled by terrain and load. Blocks in the tag `tradewind_wagons:roads` (path, gravel, cobblestone, stone bricks) wear at 0.5x. Each passenger adds 10%, capped at +50%.
- Only wagons with a player in the rig wear (a player aboard, riding or leading the pulling horse, or hauling the push cart). Set `wear.wearPlayerWagonsOnly = false` to wear every moving wagon.
- States: sound, worn, damaged, broken. Action-bar messages mark each change; mounting shows the wheel percentage.
- At breakdown the wagon is held at a full stop (Trotting Wagons: speed zeroed each tick; Icy's cart: the bound horse is rooted).
- Right-click the wagon with a spare wheel (item tag `tradewind_wagons:wheels`, default Icy's wheel) to fit it. A wheel taken off a still-working wagon comes back with its wear shown in the tooltip; a broken one is scrap.
- Broken wagons look broken on clients with the mod: a missing wheel, the wagon rolled onto its axle, tail sag, smoke and splinters (uses GeckoLib's render events).

### Push cart
`tradewind_wagons:push_cart`: a hand cart. Craft it from a boat, two wheels and an iron ingot (axle). Right-click to take hold, right-click again to let go, sneak + right-click for its 9-slot storage. It slows the puller (30%, more as it fills), wears 3x faster than a wagon, and breaks down like the wagons. Written from scratch.

### With Improved Horseshoes for Icy (optional)
Hoofwear becomes the single detector for "a horse is pulling this wagon", so both mods agree on wear, and the Farrier Station gains wheel repair: a worn wheel plus iron ingots makes a repaired wheel.

### Trotting Wagons iron repair
Right-click a Trotting Wagons wagon with an iron ingot: its own HP repair also removes wheel wear, or, at full HP, the ingot removes wear alone.

### Config
`config/tradewind_wagons-common.toml`: `wear.blocksPerPoint` (60), `wear.roadMultiplier` (0.5), `wear.loadPerPassenger` (0.1), `wear.loadCap` (0.5), `wear.wearPlayerWagonsOnly` (true), `pushCart.*` (wear multiplier, slowdown, storage rows), `service.ironWearPerIngot` (35), `hosts.trottingWagons`, `hosts.icysCart`, `messages`. Wheel and road tags are datapack-overridable.

### Known limitations
- Crashed look seen in a real client for the push cart, the Trotting Wagons Conestoga and Icy's horse cart. Not seen: Royal and Armored wagons.
- Untested: wheel roll direction, crafting the push cart by hand in survival.
- Combat damage still destroys wagons through each host mod's own model; wear never does.
- Trotting Wagons only lets vanilla horses pull by default; to let Icy's breeds pull, list their entity ids in `allowed_entities` of Trotting Wagons' server config.

Not affiliated with Icy's Better Horses or Trotting Wagons. No code or assets from either are included. MIT licensed.
