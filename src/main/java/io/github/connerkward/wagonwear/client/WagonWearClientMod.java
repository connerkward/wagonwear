package io.github.connerkward.wagonwear.client;

import io.github.connerkward.wagonwear.WagonWearMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

/** Client-only entry point (never constructed on a dedicated server). The crashed look needs GeckoLib, a host dependency. */
@Mod(value = WagonWearMod.MODID, dist = Dist.CLIENT)
public final class WagonWearClientMod {
    public WagonWearClientMod() {
        if (ModList.get().isLoaded("geckolib")) WagonWearClient.init();
    }
}
