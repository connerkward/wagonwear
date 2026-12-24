package io.github.connerkward.wagonwear;

import io.github.connerkward.wagonwear.WearModel.State;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

/** Server-side wheel wear: tracks host wagons, accrues wear by distance, breaks them down, and handles wheel replacement. */
public final class WagonWearEvents {
    static final TagKey<Item> WHEELS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(WagonWearMod.MODID, "wheels"));
    static final TagKey<Block> ROADS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(WagonWearMod.MODID, "roads"));
    private static final double MAX_STEP = 8.0; // blocks per tick above which a move is a teleport, not travel

    private static final List<WagonHost> HOSTS = new ArrayList<>();
    private static final Map<Entity, WagonHost> TRACKED = new WeakHashMap<>();
    private static final Map<Entity, Vec3> LAST = new WeakHashMap<>();
    /** What clients were last told about each wagon, so a broken flag changed from outside (data command, other mod) still syncs. */
    private static final Map<Entity, Boolean> SYNCED = new WeakHashMap<>();

    private WagonWearEvents() {}

    static void addHost(WagonHost host) { HOSTS.add(host); }

    private static WagonHost hostFor(Entity e) {
        for (WagonHost h : HOSTS) if (h.enabled() && h.matches(e)) return h;
        return null;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent ev) {
        if (!(ev.getLevel() instanceof ServerLevel)) return;
        WagonHost host = hostFor(ev.getEntity());
        if (host != null) TRACKED.put(ev.getEntity(), host);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent ev) {
        TRACKED.remove(ev.getEntity());
        LAST.remove(ev.getEntity());
        SYNCED.remove(ev.getEntity());
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post ev) {
        if (!(ev.getLevel() instanceof ServerLevel level)) return;
        for (Map.Entry<Entity, WagonHost> en : new ArrayList<>(TRACKED.entrySet())) {
            Entity wagon = en.getKey();
            if (wagon.level() != level || wagon.isRemoved()) continue;
            tickWagon(level, wagon, en.getValue());
        }
    }

    /**
     * True when hoofwear is installed: it alone decides when a horse pulls a wagon (CartPullEvent), and horse-drawn hosts accrue wear
     * from that signal only. Without hoofwear, wagonwear measures the wagon's own movement.
     */
    static boolean pullSignal = false;

    private static void tickWagon(ServerLevel level, Entity wagon, WagonHost host) {
        Vec3 now = wagon.position();
        Vec3 prev = LAST.put(wagon, now);
        boolean isBroken = WagonCondition.broken(wagon);
        Boolean told = SYNCED.get(wagon);
        if (told == null ? isBroken : told != isBroken) WagonWearNet.broadcast(wagon, isBroken);
        SYNCED.put(wagon, isBroken);
        if (isBroken) {
            host.holdStopped(wagon);
            return;
        }
        if (host.horseDrawn() && pullSignal) return; // wear comes from HoofwearBridge, never from our own detection
        if (prev == null) return;
        double dist = Math.hypot(now.x - prev.x, now.z - prev.z);
        if (dist < 0.001 || dist > MAX_STEP) return;
        accrue(level, wagon, dist, null);
    }

    /** civ-layer convoy entities (caravan wagons, draft mules, escorts) carry this tag; they never wear. */
    static final String CONVOY_TAG = "civlayer.convoy";

    /** A player rides (any seat) or leads the horse. */
    static boolean playerOnHorse(Entity horse) {
        if (horse instanceof net.minecraft.world.entity.Leashable l && l.getLeashHolder() instanceof Player) return true;
        for (Entity e : horse.getIndirectPassengers()) if (e instanceof Player) return true;
        return false;
    }

    /**
     * The wear gate (config wear.wearPlayerWagonsOnly). True when the gate is off, or when a player is in the rig: on the wagon,
     * on/leading the pulling horse (known when hoofwear reports the pull), or as the host's own driver. Convoy-tagged never.
     */
    static boolean wears(Entity wagon, @javax.annotation.Nullable Entity horse, @javax.annotation.Nullable WagonHost host) {
        if (!WagonWearConfig.PLAYER_WAGONS_ONLY.get()) return true;
        if (wagon.getTags().contains(CONVOY_TAG) || (horse != null && horse.getTags().contains(CONVOY_TAG))) return false;
        for (Entity e : wagon.getIndirectPassengers()) if (e instanceof Player) return true;
        if (horse != null && playerOnHorse(horse)) return true;
        return host != null && host.drivenByPlayer(wagon);
    }

    /** Adds {@code dist} blocks of travel to a tracked, unbroken wagon, if the wear gate lets it. Server thread only. */
    static void accrue(ServerLevel level, Entity wagon, double dist, @javax.annotation.Nullable Entity horse) {
        if (WagonCondition.broken(wagon)) return;
        if (!wears(wagon, horse, TRACKED.get(wagon))) return;
        Vec3 now = wagon.position();
        boolean road = level.getBlockState(BlockPos.containing(now.x, now.y - 0.2, now.z)).is(ROADS);
        WagonHost host = TRACKED.get(wagon);
        double terrain = (road ? WagonWearConfig.ROAD_MULTIPLIER.get() : 1.0) * (host == null ? 1.0 : host.wearMultiplier());
        double load = WearModel.loadMultiplier(wagon.getPassengers().size(),
                WagonWearConfig.LOAD_PER_PASSENGER.get(), WagonWearConfig.LOAD_CAP.get())
                + (host == null ? 0.0 : host.cargoFraction(wagon) * WagonWearConfig.LOAD_CAP.get());

        float before = WagonCondition.wear(wagon);
        float after = WearModel.accrue(before, dist, terrain, load, WagonWearConfig.BLOCKS_PER_POINT.get());
        State was = WearModel.state(before);
        State is = WearModel.state(after);
        WagonCondition.set(wagon, after, is == State.BROKEN);
        if (was != is) announce(level, wagon, is);
        if (is == State.BROKEN && was != State.BROKEN) WagonWearNet.broadcast(wagon, true);
    }

    /** Distance reported by hoofwear's pull signal for a wagon we track (a disabled or unknown host is ignored). */
    static void accrueFromSignal(Entity wagon, Entity horse, double dist) {
        if (!TRACKED.containsKey(wagon) || !(wagon.level() instanceof ServerLevel level)) return;
        accrue(level, wagon, dist, horse);
    }

    static boolean isTracked(Entity wagon) { return TRACKED.containsKey(wagon); }

    /** A player who starts tracking an already-broken wagon (join, chunk load, walking up) needs to be told. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking ev) {
        if (!(ev.getEntity() instanceof ServerPlayer player)) return;
        Entity wagon = ev.getTarget();
        if (TRACKED.containsKey(wagon) && WagonCondition.broken(wagon)) WagonWearNet.sendTo(player, wagon, true);
    }

    private static void announce(ServerLevel level, Entity wagon, State state) {
        if (!WagonWearConfig.MESSAGES.get() || state == State.SOUND) return;
        Component msg = Component.translatable("message.tradewind_wagons.state." + state.name().toLowerCase());
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(wagon) <= 32 * 32 || p.getVehicle() == wagon) p.displayClientMessage(msg, true);
        }
        if (state == State.BROKEN) {
            level.playSound(null, wagon.blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 1.0f, 0.7f);
        }
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent ev) {
        if (!ev.isMounting() || !(ev.getEntityMounting() instanceof ServerPlayer player)) return;
        if (!WagonWearConfig.MESSAGES.get()) return;
        SEATED.put(player, player.level().getGameTime() + AFTER_MOUNT_LINE);
    }

    /** Players who just sat down, with the tick to tell them how the wheels are. */
    private static final Map<ServerPlayer, Long> SEATED = new java.util.WeakHashMap<>();
    /** The client writes its own "press Shift to dismount" over the hotbar for 60 ticks; anything sent as you mount is never seen. */
    private static final int AFTER_MOUNT_LINE = 50;

    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post ev) {
        if (!(ev.getEntity() instanceof ServerPlayer player)) return;
        Long at = SEATED.get(player);
        if (at == null || player.level().getGameTime() < at) return;
        SEATED.remove(player);
        Component line = seatedLine(player.getVehicle());
        if (line != null) player.displayClientMessage(line, true);
    }

    /** On a wagon: how the wheels are. On a horse hitched to a broken one: why it will not move. Null: nothing to say. */
    @javax.annotation.Nullable
    static Component seatedLine(@javax.annotation.Nullable Entity seat) {
        if (seat == null) return null;
        if (TRACKED.containsKey(seat)) {
            return Component.translatable("message.tradewind_wagons.condition", WearModel.conditionPercent(WagonCondition.wear(seat)));
        }
        for (Map.Entry<Entity, WagonHost> en : TRACKED.entrySet()) {
            Entity wagon = en.getKey();
            if (wagon.level() == seat.level() && WagonCondition.broken(wagon) && en.getValue().pulledBy(wagon, seat)) {
                return Component.translatable("message.tradewind_wagons.horse_held");
            }
        }
        return null;
    }

    /** Right-clicking a tracked wagon with a wheel (tag tradewind_wagons:wheels) fits it: wear resets, broken clears. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific ev) {
        if (fit(ev, ev.getTarget())) {
            ev.setCanceled(true);
            ev.setCancellationResult(InteractionResult.sidedSuccess(ev.getLevel().isClientSide));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract ev) {
        if (fit(ev, ev.getTarget())) {
            ev.setCanceled(true);
            ev.setCancellationResult(InteractionResult.sidedSuccess(ev.getLevel().isClientSide));
        }
    }

    /** @return true when the click was a wheel fitting and the caller must cancel the event */
    private static boolean fit(PlayerInteractEvent ev, Entity target) {
        // The client must make the same call as the server: TRACKED is server-only, so it asks the host list. If the client let the
        // click through, it would follow the interact-at packet with a plain interact packet; by then the server has used up the
        // wheel (empty hand), so that second packet reached the wagon and seated the player in it (2026-12-07 client check).
        boolean client = ev.getLevel().isClientSide;
        if (client ? hostFor(target) == null : !TRACKED.containsKey(target)) return false;
        Player player = ev.getEntity();
        ItemStack stack = player.getItemInHand(ev.getHand());
        if (!stack.is(WHEELS)) return false;
        if (client) return true;

        float wear = WagonCondition.wear(target);
        boolean wasBroken = WagonCondition.broken(target);
        float newWear = WheelWear.get(stack); // a fresh wheel is 0; a repaired-but-worn spare carries its own wear
        if (!wasBroken && newWear >= wear) {
            player.displayClientMessage(Component.translatable("message.tradewind_wagons.good"), true);
            return true;
        }
        // The wheel coming off goes back to the player if it still has life in it (a broken one is scrap).
        ItemStack removed = ItemStack.EMPTY;
        if (!wasBroken && wear > 0f && wear < WearModel.MAX_WEAR) removed = WheelWear.withWear(stack, wear);
        WagonCondition.set(target, newWear, false);
        if (wasBroken) WagonWearNet.broadcast(target, false);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (!removed.isEmpty()) player.getInventory().placeItemBackInInventory(removed);
        ev.getLevel().playSound(null, target.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable("message.tradewind_wagons.replaced"), true);
        return true;
    }
}
