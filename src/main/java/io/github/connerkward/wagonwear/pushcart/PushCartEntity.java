package io.github.connerkward.wagonwear.pushcart;

import io.github.connerkward.wagonwear.WagonWearConfig;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A hand cart pulled by a player ("player draft class"): right-click to take hold, right-click again to let go, sneak + right-click
 * to open its storage (1 row of 9 by default; a horse wagon carries far more). The puller is slowed (config slowdown + loadSlowdown
 * scaled by how full the cart is) and the small wheels wear faster (config wearMultiplier). It trails the puller by a fixed
 * handle length, climbs one-block steps, and lets go if the puller gets too far ahead. Wheel wear (WagonWearEvents) applies
 * to it like any other wagon.
 */
public class PushCartEntity extends Entity {
    static final double HANDLE = 2.2;     // blocks behind the puller the cart sits
    static final double LET_GO = 6.0;     // distance at which the cart is dropped
    static final double MAX_SPEED = 0.22; // blocks per tick (a walk; the puller is slowed below this anyway)
    private static final ResourceLocation DRAG_ID = ResourceLocation.fromNamespaceAndPath("tradewind_wagons", "push_cart_drag");

    private Player puller; // transient: a cart is never still held after a save/load or the puller leaving
    private final int rows = WagonWearConfig.PUSH_STORAGE_ROWS.get();
    private final SimpleContainer cargo = new SimpleContainer(rows * 9) {
        @Override public boolean stillValid(Player p) { return !isRemoved() && p.distanceToSqr(PushCartEntity.this) <= 64.0; }
    };
    private Player dragged; // the player currently carrying our speed modifier

    public PushCartEntity(EntityType<? extends PushCartEntity> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override public float maxUpStep() { return 1.0f; }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override public ItemStack getPickResult() { return new ItemStack(PushCartRegistry.PUSH_CART_ITEM.get()); }

    public void release() { setPuller(null); }

    /** How full the storage is, 0..1 (by slots used, ignoring stack size: a simple, predictable load). */
    public double fill() {
        int used = 0;
        for (int i = 0; i < cargo.getContainerSize(); i++) if (!cargo.getItem(i).isEmpty()) used++;
        return used / (double) cargo.getContainerSize();
    }

    private void setPuller(Player p) {
        if (p != puller) clearDrag();
        puller = p;
    }

    private void clearDrag() {
        if (dragged != null) {
            AttributeInstance a = dragged.getAttribute(Attributes.MOVEMENT_SPEED);
            if (a != null) a.removeModifier(DRAG_ID);
            dragged = null;
        }
    }

    private void applyDrag(Player p) {
        AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a == null) return;
        double pen = Math.min(0.95, WagonWearConfig.PUSH_SLOWDOWN.get() + WagonWearConfig.PUSH_LOAD_SLOWDOWN.get() * fill());
        a.addOrUpdateTransientModifier(new AttributeModifier(DRAG_ID, -pen, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        dragged = p;
    }

    @Override
    public void remove(RemovalReason reason) {
        clearDrag();
        super.remove(reason);
    }
    public boolean isPulled() { return puller != null; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) {
            MenuType<?> type = rows == 1 ? MenuType.GENERIC_9x1 : rows == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x3;
            player.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ChestMenu(type, id, inv, cargo, rows),
                    Component.translatable("entity.tradewind_wagons.push_cart")));
            return InteractionResult.CONSUME;
        }
        boolean grab = player != puller;
        setPuller(grab ? player : null);
        player.displayClientMessage(Component.translatable(grab ? "message.tradewind_wagons.push_cart.grab" : "message.tradewind_wagons.push_cart.release"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || level().isClientSide || isRemoved()) return false;
        if (source.getEntity() instanceof Player) {
            Containers.dropContents(level(), blockPosition(), cargo);
            spawnAtLocation(getPickResult());
            discard();
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        Player p = puller;
        Vec3 push = Vec3.ZERO;
        if (p != null && p.isAlive() && !p.isRemoved() && p.level() == level() && !p.isSpectator()
                && p.distanceToSqr(this) <= LET_GO * LET_GO) {
            Vec3 to = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
            double d = to.length();
            if (d > 1.0e-3) {
                Vec3 dir = to.scale(1.0 / d);
                setYRot((float) (Math.toDegrees(Math.atan2(-dir.x, dir.z))));
                double gap = d - HANDLE;
                if (gap > 0.05) push = dir.scale(Math.min(MAX_SPEED, gap * 0.5));
            }
        } else if (puller != null) {
            setPuller(null);
        }
        if (puller != null) { if (tickCount % 10 == 0 || dragged == null) applyDrag(puller); } else clearDrag();
        yRotO = getYRot();
        Vec3 v = new Vec3(push.x, getDeltaMovement().y - 0.08, push.z);
        move(MoverType.SELF, v);
        setDeltaMovement(0, onGround() ? 0 : v.y * 0.98, 0);
    }

    /** Called by the wear layer when broken down: drop the handle and stand still. */
    public void holdStill() {
        setPuller(null);
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        puller = null;
        NonNullList<ItemStack> items = NonNullList.withSize(cargo.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int i = 0; i < items.size(); i++) cargo.setItem(i, items.get(i));
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> items = NonNullList.withSize(cargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, cargo.getItem(i));
        ContainerHelper.saveAllItems(tag, items, registryAccess());
    }
}
