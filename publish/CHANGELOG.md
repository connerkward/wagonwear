# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Jar name: `tradewind_wagons-1.21.1-neoforge-<version>.jar`.

## [1.1.2]

- When you get on, a wagon tells you what condition its wheels are in. If a horse cannot pull because the cart behind has a broken wheel, it says so.

## [1.1.1]

### Fixed
- A wagon whose wheels were broken some way other than ordinary driving (a command, another mod) now shows the broken-down look to nearby players too; before, only wear that ran out on the road did.

## [1.1.0]

### Changed
- Push cart moved to its own mod, Push Carts: Repushed (`tradewind_push_carts`). This mod no longer adds `tradewind_wagons:push_cart`; the new mod aliases the old id, so carts in existing worlds carry over.
- Removed the `pushCart.*` config keys.

## [0.5.0]

First public release, for Minecraft 1.21.1 on NeoForge. Needs Icy's Better Horses; Trotting Wagons, GeckoLib and Improved Horseshoes for Icy are optional.

### Added
- Wheel wear for Icy's Better Horses carts and Trotting Wagons wagons: distance x terrain (roads 0.5x) x load. Wagons are never destroyed by wear.
- Breakdown: the wagon is held at a full stop until a spare wheel (item tag `tradewind_wagons:wheels`, default Icy's wheel) is fitted by right-click. A wheel taken off a working wagon keeps its wear.
- Push cart (`tradewind_wagons:push_cart`): a hand cart a player hauls instead of a horse. Recipe: a boat, two wheels and an iron ingot. 9-slot storage, slows the puller, 3x wheel wear.
- Broken-down look on clients: missing wheel, rolled onto the axle, tail sag, smoke and splinters.
- With Improved Horseshoes for Icy: one shared "horse is pulling this wagon" signal for wear, and wheel repair at the Farrier Station (worn wheel + iron ingots).
- Trotting Wagons: iron-ingot repair also removes wheel wear.
- Config `config/tradewind_wagons-common.toml`; datapack-overridable wheel and road tags.

### Changed
- Only wagons with a player in the rig wear (`wear.wearPlayerWagonsOnly`, default `true`). Set it to `false` to wear every moving wagon.

### Fixed
- Fitting a spare wheel in survival no longer also seats you in the wagon (Trotting Wagons).

### Notes
- Install on both client and server (the mod adds an entity and an item).
- Combat damage still destroys wagons through each host mod's own model.
