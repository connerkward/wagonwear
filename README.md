# Wagons and Carts for Icy's Better Horses (`wagonwear`) — NeoForge 1.21.1

One shared wheel-wear model for **Icy's Better Horses** carts/draft wagons and **Trotting Wagons** wagons.
Wagons are never destroyed by wear. Wheels wear with distance; at the limit a wheel is consumed, the wagon
**stops dead** (full stop, no crawl) until a spare wheel is fitted or the wheels are repaired.

## Spec (decided)
- **Damage scope: wheels only.** Wear damages the wheels and nothing else: no hull damage, no HP loss, never destroys the wagon.
- **A broken wheel stops the wagon dead.** Every tick the wagon is held at zero speed (no crawl, no limp mode) until the wheel is repaired or replaced.

## Behaviour
- **Wear** accrues server-side from distance travelled on the ground: `distance × terrain × load ÷ blocksPerPoint`.
  100 points = broken. Stored in the wagon's `tradewind_wagons:wheels` data attachment (`neoforge:attachments` in entity NBT), so it survives chunk unload and restart.
- **Terrain:** blocks in the tag `tradewind_wagons:roads` (path, gravel, cobble, stone bricks) wear wheels at `roadMultiplier` (default 0.5×).
- **Load:** +10 % per passenger, capped at +50 %.
- **States:** sound (<40 wear) → worn (<75) → damaged (<100) → broken (100). Action-bar message on each change; mounting shows `Wheels: NN%`.
- **Breakdown:** the wagon is held at a dead stop until repaired. Trotting Wagons: its private `speedLevel`/`currentSpeed` are zeroed each tick. Icy's cart: the bound horse is rooted.
- **Replace:** right-click the wagon with a wheel (item tag `tradewind_wagons:wheels`, default `icys-better-horses:wheel`). Consumes one wheel (not in creative) and sets the wagon's wear to the wheel's own wear (0 for a fresh one). Works before breakdown too; a spare that is no better than the fitted wheels is refused. The wheel taken off a still-working wagon is handed back with its wear (`tradewind_wagons:wear` item component, shown in the tooltip); a broken wheel is scrap.

## With Improved Horseshoes for Icy (`hoofwear`) - optional, both directions
Each mod works alone. Together:
- **One pull detector.** Hoofwear alone decides "this horse is pulling this wagon" (Icy's Horse Cart, or a Trotting Wagons wagon Icy's has hitched the horse to) and publishes it as `CartPullEvent.Start/Stop/Distance` on the game bus. With hoofwear present, wagonwear does **not** measure Icy's-cart or Trotting-Wagons movement itself: their wear accrues from `CartPullEvent.Distance` only, so the two mods cannot disagree (hoofwear's own 1.5x cart hoof wear uses the same detector). Without hoofwear, wagonwear measures the wagon's own movement as before. The push cart is unaffected (player-pulled, always self-measured). Consequence: with hoofwear installed, a horse-drawn wagon that hoofwear does not see as pulled (horse not hitched by Icy's) accrues no wear.
- **Farrier Station: wheel repair.** Wagonwear registers `tradewind_wagons:wheel_repair` with hoofwear's `HoofWearApi.registerFarrierService`: a worn spare wheel (left) + iron ingots (right) -> repaired wheel, `service.ironWearPerIngot` (35) wear per ingot, 0 XP.

## Trotting Wagons: wear accounting and the HP pool
Icy's hitching of Trotting Wagons wagons is only the `allowed_entities` config line in `trotting_wagons-server.toml`; wagonwear adds no hitching code. Every Trotting Wagons wagon is registered with the wear accounting (`TrottingWagonsHost`).
Trotting Wagons' own HP pool (combat damage, destroys the wagon at 0) is **mapped, not suppressed**: it stays as the hull/combat model, and its iron-ingot repair doubles as the wheel service. Right-click with an iron ingot: if the wagon is damaged, Trotting Wagons heals and takes the ingot as usual and the same click also removes `ironWearPerIngot` wear; if the wagon is at full HP and its wheels are worn, wagonwear takes the ingot and removes the wear instead. HP and wear are separate pools: wear never touches HP. Why map: suppressing HP would remove Trotting Wagons' combat model for no gain, while one familiar item (iron) servicing both gives the service mechanic without a new item or UI.

- **Broken-down look (client):** a broken wagon loses a rear wheel, its tail sags, and it smokes and sheds splinters. Wagons from Trotting Wagons and Icy's are redrawn via GeckoLib's render events (needs the mod on the client; a client without it just doesn't see the look).

## Push Cart (`tradewind_wagons:push_cart`) - the human pull cart
The "player draft class": a hand cart a player hauls instead of a horse. Written from scratch (the existing Pull Cart mods are GPL-2.0 and cannot go in an MIT mod). Crafted from **a boat + 2 wheels + an iron ingot as the axle** (`tradewind_wagons:wheels` tag, so Icy's wheel works).
- **Grab / let go:** right-click the cart to take hold (action-bar message), right-click again to let go. It trails you by a short handle, climbs one-block steps, and lets go if you get more than 6 blocks ahead, die, leave, or the wheels break. Hit it to pick it up (contents drop).
- **Storage (max load):** sneak + right-click opens its storage, 9 slots (`pushCart.storageRows`, 1 to 3). A horse wagon carries far more. Contents persist.
- **Slower than a horse:** the puller's walking speed is cut by `pushCart.slowdown` (30 %) plus up to `pushCart.loadSlowdown` (30 %) more as slots fill; the cart itself caps at 0.22 blocks/tick. Full cart = about 60 % of normal walking speed.
- **Small wheels:** wear is multiplied by `pushCart.wearMultiplier` (3x), about 2000 blocks off-road per wheel (a horse wagon: 6000). A full cart also adds up to `wear.loadCap` extra wear. Same wheel item, `tradewind_wagons:wear` component, Farrier Station `wheel_repair`, wheels-only damage, broken wheel = dead stop (the cart is dropped and held still) as for every wagon.
- **One detector:** the push cart is player-pulled, so only wagonwear measures it; hoofwear's pull signal covers horses only.
Own ModelPart model with spoked wheels and a generated texture; needs the mod on both client and server.

## Config — `config/tradewind_wagons-common.toml`
| key | default |
|---|---|
| `wear.blocksPerPoint` | 60 (≈ 6000 blocks off-road per wheel) |
| `wear.roadMultiplier` | 0.5 |
| `wear.loadPerPassenger` / `wear.loadCap` | 0.1 / 0.5 |
| `wear.wearPlayerWagonsOnly` | true (only wagons with a player aboard, on/leading the horse, or hauling the push cart wear; NPC/caravan and `civlayer.convoy` wagons never) |
| `pushCart.wearMultiplier` | 3.0 |
| `pushCart.slowdown` / `pushCart.loadSlowdown` | 0.3 / 0.3 |
| `pushCart.storageRows` | 1 (9 slots) |
| `service.ironWearPerIngot` | 35 |
| `hosts.trottingWagons` / `hosts.icysCart` | true / true |
| `messages` | true |

Datapack-overridable: `data/tradewind_wagons/tags/item/wheels.json`, `data/tradewind_wagons/tags/block/roads.json`.

## Install
NeoForge 1.21.1 (21.1.x, built against 21.1.268, Java 21). Put the jar in `mods/` on **both client and server** (it registers an entity and an item). Requires Icy's Better Horses >= 2.1.0 (which itself needs GeckoLib). Optional: Trotting Wagons >= 21.0.2, Improved Horseshoes for Icy (hoofwear) >= 1.5.0, GeckoLib >= 4.7.5 (crashed look). Current version 0.5.0. Tested with Icy's 2.1.8, Trotting Wagons 21.0.2, GeckoLib 4.9.6.

## Compatibility
- Requires **Icy's Better Horses ≥ 2.1.0** (mod id `icys_better_horses`). **Trotting Wagons ≥ 21.0.2** (1.21.1) is optional — adapters load only when their host is present.
- Trotting Wagons only lets vanilla horses pull by default; to let Icy's breeds pull, list their entity ids in `allowed_entities` of `trotting_wagons-server.toml` (this mod does not edit it).
- Combat damage still destroys wagons through each host's own model (Icy's hit accumulator, Trotting Wagons HP). Wear never destroys.

## Known limitations / untested
- Server-side wear, data attachment and breakdown are verified on NeoForge 1.21.1 for Icy's carts, Trotting Wagons and the push cart. The crashed look was seen in a real 1.21.1 client for the push cart, the Trotting Wagons Conestoga and Icy's horse cart. Not seen: Royal/Armored wagons.
- Untested: wheel roll direction, hand-crafting the recipe in survival.
- Wear skips any entity (wagon or pulling horse) carrying the entity tag `civlayer.convoy` (used by a companion caravan mod; harmless without it). Not configurable yet.

## Build
```
./tools/fetch_hosts.sh                      # compile-only host jars into libs/ (gitignored, never shipped)
# plus a hoofwear API jar: put tradewind_horseshoes-1.21.1-neoforge-<ver>.jar in libs/, or pass -PhoofwearJar=<path>
JAVA_HOME=<jdk21> ./gradlew build           # ModDevGradle; jar in build/libs/
```
Inside the monorepo the build also finds `../hoofwear-mod/build/libs/tradewind_horseshoes-1.21.1-neoforge-*.jar`.

## License
MIT. Built against Icy's Better Horses (BML-1.0) and Trotting Wagons as compile-only dependencies; no code or assets from either are included.
