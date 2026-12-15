package io.github.connerkward.wagonwear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;

/**
 * Draws a broken-down wagon as a crashed wagon: one wheel gone, the body rolled onto that side until the bare axle meets the
 * ground, the tail dropped, a smoke column and falling splinters. Client only. Only visuals: the server decides when a wagon is
 * broken (see WagonWearNet).
 */
public final class WagonWearClient {
    private static final float TAIL_DOWN_DEGREES = 5.0f;

    /** Per host: the wheel bone(s) we hide, and its geometry (blocks) so the roll puts the axle end on the ground. */
    private record Look(String[] bones, double halfTrack, double axleHeight) {
        /** Roll that drops the missing-wheel side by the axle height, pivoting on the surviving wheel's ground contact. */
        float rollDegrees() { return (float) Math.toDegrees(Math.asin(Math.min(0.9, axleHeight / (2.0 * halfTrack)))); }
    }

    private static final Look ROYAL = new Look(new String[]{"octagon4"}, 1.11, 0.66);
    private static final Look CONESTOGA = new Look(new String[]{"bone"}, 1.00, 0.53);
    private static final Look ICYS = new Look(new String[]{"wheel3", "wheel5"}, 1.15, 0.69);
    static final Look PUSH_CART = new Look(new String[0], 0.656, 0.4375);

    // Pre/Post bracket one render call: remember what Pre changed so Post undoes exactly that.
    private static boolean pushed = false;
    private static final List<GeoBone> hiddenBones = new ArrayList<>();

    private WagonWearClient() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(WagonWearClient.class);
    }

    private static Look lookFor(Entity wagon) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(wagon.getType());
        String id = key.toString();
        return switch (id) {
            case "trotting_wagons:royal_wagon" -> ROYAL;
            case "trotting_wagons:conestoga_wagon", "trotting_wagons:armored_wagon" -> CONESTOGA;
            case "tradewind_wagons:push_cart" -> PUSH_CART;
            default -> ICYS; // Icy's cart and large cart
        };
    }

    /** Roll degrees for the push cart renderer (same maths, one source). */
    public static float pushCartRollDegrees() { return PUSH_CART.rollDegrees(); }

    public static double pushCartHalfTrack() { return PUSH_CART.halfTrack(); }

    @SubscribeEvent
    public static void onPreRender(GeoRenderEvent.Entity.Pre ev) {
        Entity wagon = ev.getEntity();
        if (wagon == null || !ClientBroken.is(wagon.getId())) return;
        Look look = lookFor(wagon);

        PoseStack ps = ev.getPoseStack();
        ps.pushPose();
        pushed = true;
        // Outermost transform, so it is in world axes. The hidden wheel is on the entity's left; roll about its forward axis,
        // pivoting at the surviving (right) wheel's ground contact, so the left axle end lands on the ground.
        float yaw = Mth.rotLerp(ev.getPartialTick(), wagon.yRotO, wagon.getYRot()) * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);   // forward
        double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);  // right
        double px = rx * look.halfTrack(), pz = rz * look.halfTrack();
        ps.translate(px, 0.0, pz);
        ps.mulPose(new Quaternionf().rotationAxis(-look.rollDegrees() * Mth.DEG_TO_RAD, (float) fx, 0f, (float) fz));
        ps.translate(-px, 0.0, -pz);
        // and the tail sags a little (pitch about the wagon's right-hand axis)
        ps.mulPose(new Quaternionf().rotationAxis(TAIL_DOWN_DEGREES * Mth.DEG_TO_RAD, (float) -fz, 0f, (float) fx));

        // the large Icy's cart has a rear (wheel3) and a front (wheel5) wheel on each side; the small one only wheel3
        for (String name : look.bones()) {
            ev.getModel().getBone(name).ifPresent(bone -> {
                bone.setHidden(true);
                hiddenBones.add(bone);
            });
        }
    }

    @SubscribeEvent
    public static void onPostRender(GeoRenderEvent.Entity.Post ev) {
        for (GeoBone bone : hiddenBones) bone.setHidden(false);
        hiddenBones.clear();
        if (pushed) {
            ev.getPoseStack().popPose();
            pushed = false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post ev) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || ClientBroken.all().isEmpty()) return;
        long t = level.getGameTime();
        var rnd = level.random;
        for (int id : new ArrayList<>(ClientBroken.all())) {
            Entity wagon = level.getEntity(id);
            if (wagon == null || wagon.isRemoved()) continue;
            Look look = lookFor(wagon);
            float yaw = wagon.getYRot() * Mth.DEG_TO_RAD;
            // the bare axle end: out on the entity's left (+cos, +sin), on the ground
            double ax = wagon.getX() + Mth.cos(yaw) * look.halfTrack();
            double az = wagon.getZ() + Mth.sin(yaw) * look.halfTrack();
            double ay = wagon.getY() + 0.25;

            // a steady, tall smoke column from the wrecked wheel station
            if (t % 2 == 0) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                        ax + rnd.nextGaussian() * 0.12, ay + 0.2, az + rnd.nextGaussian() * 0.12,
                        rnd.nextGaussian() * 0.01, 0.06 + rnd.nextDouble() * 0.04, rnd.nextGaussian() * 0.01);
            }
            level.addParticle(ParticleTypes.LARGE_SMOKE, ax + rnd.nextGaussian() * 0.25, ay + 0.3,
                    az + rnd.nextGaussian() * 0.25, 0.0, 0.04, 0.0);
            if (t % 3 == 0) {
                level.addParticle(ParticleTypes.SMOKE, ax + rnd.nextGaussian() * 0.35, ay + 0.5,
                        az + rnd.nextGaussian() * 0.35, rnd.nextGaussian() * 0.02, 0.05, rnd.nextGaussian() * 0.02);
            }
            // splinters and dust shaken off now and then
            if (t % 10 == 0) {
                for (int i = 0; i < 5; i++) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()),
                            ax + rnd.nextGaussian() * 0.3, ay, az + rnd.nextGaussian() * 0.3,
                            rnd.nextGaussian() * 0.06, 0.10 + rnd.nextDouble() * 0.06, rnd.nextGaussian() * 0.06);
                }
            }
            if (t % 25 == 0) {
                level.addParticle(ParticleTypes.POOF, ax, ay + 0.1, az, rnd.nextGaussian() * 0.03, 0.02, rnd.nextGaussian() * 0.03);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent ev) {
        if (ev.getLevel().isClientSide()) ClientBroken.set(ev.getEntity().getId(), false);
    }

    @SubscribeEvent
    public static void onLoggedOut(ClientPlayerNetworkEvent.LoggingOut ev) {
        ClientBroken.clear();
    }
}
