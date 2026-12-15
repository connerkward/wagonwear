package io.github.connerkward.wagonwear;

import io.github.connerkward.hoofwear.api.CartPullEvent;
import io.github.connerkward.hoofwear.api.HoofWearApi;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The only coupling to hoofwear ("Improved Horseshoes for Icy"). Never loaded unless hoofwear is present. Hoofwear decides when a
 * horse is pulling a wagon; this class only listens, so the two mods cannot disagree about it. Wear for horse-drawn hosts accrues
 * from {@link CartPullEvent.Distance}; the Farrier Station gets the wheel repair service.
 */
final class HoofwearBridge {
    private HoofwearBridge() {}

    static void init() {
        WagonWearEvents.pullSignal = true;
        NeoForge.EVENT_BUS.register(HoofwearBridge.class);
        HoofWearApi.registerFarrierService(new WheelRepairService());
        WagonWearMod.LOGGER.info("hoofwear found: wear for horse-drawn wagons follows its cart-pull signal; wheel repair registered at the Farrier Station");
    }

    private static String name(CartPullEvent ev) {
        return ev.getWagon().getType().builtInRegistryHolder().key().location().toString();
    }

    @SubscribeEvent
    public static void onPullStart(CartPullEvent.Start ev) {
        if (WagonWearEvents.isTracked(ev.getWagon()))
            WagonWearMod.LOGGER.info("pull start: horse {} -> {} (wear {})", ev.getHorse().getUUID(), name(ev), WagonCondition.wear(ev.getWagon()));
    }

    @SubscribeEvent
    public static void onPullStop(CartPullEvent.Stop ev) {
        if (WagonWearEvents.isTracked(ev.getWagon()))
            WagonWearMod.LOGGER.info("pull stop: horse {} -> {} (wear {})", ev.getHorse().getUUID(), name(ev), WagonCondition.wear(ev.getWagon()));
    }

    @SubscribeEvent
    public static void onPullDistance(CartPullEvent.Distance ev) {
        WagonWearEvents.accrueFromSignal(ev.getWagon(), ev.getHorse(), ev.getBlocks());
    }
}
