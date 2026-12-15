package io.github.connerkward.wagonwear;

import com.mojang.logging.LogUtils;
import io.github.connerkward.wagonwear.pushcart.PushCartHost;
import io.github.connerkward.wagonwear.pushcart.PushCartRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** Common entry point. Client-only visuals have their own entry point, {@code client.WagonWearClientMod} (dist = CLIENT). */
@Mod(WagonWearMod.MODID)
public final class WagonWearMod {
    public static final String MODID = "tradewind_wagons";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WagonWearMod(IEventBus modBus, ModContainer container) {
        PushCartRegistry.register(modBus);
        WagonCondition.register(modBus);
        WheelWear.register(modBus);
        WagonWearEvents.addHost(new PushCartHost());
        container.registerConfig(ModConfig.Type.COMMON, WagonWearConfig.SPEC);
        // Host adapters are only instantiated when their mod is present, so a missing host never loads its classes.
        if (ModList.get().isLoaded("icys_better_horses")) WagonWearEvents.addHost(new IcysCartHost());
        if (ModList.get().isLoaded("trotting_wagons")) {
            WagonWearEvents.addHost(new TrottingWagonsHost());
            NeoForge.EVENT_BUS.register(TrottingWagonsIron.class);
        }
        // Soft dependency: all hoofwear types live behind this one guarded call.
        if (ModList.get().isLoaded("tradewind_horseshoes")) HoofwearBridge.init();
        NeoForge.EVENT_BUS.register(WagonWearEvents.class);
        modBus.addListener(WagonWearNet::register);
    }
}
