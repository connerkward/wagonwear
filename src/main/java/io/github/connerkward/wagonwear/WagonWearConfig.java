package io.github.connerkward.wagonwear;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/tradewind_wagons-common.toml */
public final class WagonWearConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue BLOCKS_PER_POINT;
    public static final ModConfigSpec.DoubleValue ROAD_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LOAD_PER_PASSENGER;
    public static final ModConfigSpec.DoubleValue LOAD_CAP;
    public static final ModConfigSpec.BooleanValue PLAYER_WAGONS_ONLY;
    public static final ModConfigSpec.DoubleValue IRON_WEAR_PER_INGOT;
    public static final ModConfigSpec.BooleanValue HOST_TROTTING_WAGONS;
    public static final ModConfigSpec.BooleanValue HOST_ICYS_CART;
    public static final ModConfigSpec.DoubleValue PUSH_WEAR_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PUSH_SLOWDOWN;
    public static final ModConfigSpec.DoubleValue PUSH_LOAD_SLOWDOWN;
    public static final ModConfigSpec.IntValue PUSH_STORAGE_ROWS;
    public static final ModConfigSpec.BooleanValue MESSAGES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("wear");
        BLOCKS_PER_POINT = b.comment("Blocks of off-road travel per wear point. 100 points = broken wheel, so the default is 6000 blocks off-road.")
                .defineInRange("blocksPerPoint", 60.0, 0.01, 1_000_000.0);
        ROAD_MULTIPLIER = b.comment("Wear multiplier on tag tradewind_wagons:roads blocks (0.5 = roads halve wheel wear).")
                .defineInRange("roadMultiplier", 0.5, 0.0, 10.0);
        LOAD_PER_PASSENGER = b.comment("Extra wear per passenger aboard (0.1 = +10% each).")
                .defineInRange("loadPerPassenger", 0.1, 0.0, 5.0);
        LOAD_CAP = b.comment("Maximum extra wear from load (0.5 = at most +50%).")
                .defineInRange("loadCap", 0.5, 0.0, 10.0);
        // Conner D5 (2026-12-07): NPC/caravan wagons (civ-layer convoys, villager or mod wagons) must never wear; only players pay upkeep.
        PLAYER_WAGONS_ONLY = b.comment("Only player-driven wagons wear: a player sits on the wagon (any seat), rides or leads the horse pulling it,",
                        "or hauls the push cart. A wagon moving with no player in its rig (NPC caravans, mod-driven wagons) does not wear.",
                        "Entities tagged civlayer.convoy never wear. false = 0.4.1 behaviour (any tracked wagon that moves wears).")
                .define("wearPlayerWagonsOnly", true);
        b.pop();
        b.push("service");
        IRON_WEAR_PER_INGOT = b.comment("Wheel wear removed per iron ingot: at a Farrier Station (needs hoofwear) on a worn spare wheel, and when an iron ingot repairs a Trotting Wagons wagon.")
                .defineInRange("ironWearPerIngot", 35.0, 0.0, 100.0);
        b.pop();
        b.push("pushCart");
        PUSH_WEAR_MULTIPLIER = b.comment("Wheel wear multiplier for the player-hauled push cart (small wheels): 3 = wears 3x faster than a horse wagon on the same ground.")
                .defineInRange("wearMultiplier", 3.0, 0.0, 100.0);
        PUSH_SLOWDOWN = b.comment("Walking-speed penalty on a player hauling the cart, empty (0.3 = 30% slower).")
                .defineInRange("slowdown", 0.3, 0.0, 0.9);
        PUSH_LOAD_SLOWDOWN = b.comment("Extra speed penalty at a completely full cart, scaled by how full it is (0.3 = up to 30% more).")
                .defineInRange("loadSlowdown", 0.3, 0.0, 0.9);
        PUSH_STORAGE_ROWS = b.comment("Rows of 9 slots in the cart's storage (max load). A horse wagon carries far more. Applies to carts spawned after a restart.")
                .defineInRange("storageRows", 1, 1, 3);
        b.pop();
        b.push("hosts");
        HOST_TROTTING_WAGONS = b.comment("Track Trotting Wagons wagons (needs trotting_wagons).").define("trottingWagons", true);
        HOST_ICYS_CART = b.comment("Track Icy's Better Horses carts and draft wagons.").define("icysCart", true);
        b.pop();
        MESSAGES = b.comment("Action-bar messages on wheel state changes, mounting, and wheel replacement.").define("messages", true);
        SPEC = b.build();
    }

    private WagonWearConfig() {}
}
