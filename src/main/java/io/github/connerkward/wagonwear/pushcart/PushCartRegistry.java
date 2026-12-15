package io.github.connerkward.wagonwear.pushcart;

import io.github.connerkward.wagonwear.WagonWearMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the push cart entity and its item. */
public final class PushCartRegistry {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, WagonWearMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(WagonWearMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<PushCartEntity>> PUSH_CART = ENTITIES.register("push_cart",
            () -> EntityType.Builder.<PushCartEntity>of(PushCartEntity::new, MobCategory.MISC)
                    .sized(1.4f, 0.8f).clientTrackingRange(8).updateInterval(2)
                    .build(WagonWearMod.MODID + ":push_cart"));
    public static final DeferredHolder<Item, PushCartItem> PUSH_CART_ITEM = ITEMS.register("push_cart",
            () -> new PushCartItem(new Item.Properties().stacksTo(1)));

    private PushCartRegistry() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent ev) -> {
            if (ev.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) ev.accept(PUSH_CART_ITEM.get());
        });
    }
}
