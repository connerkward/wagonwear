package io.github.connerkward.wagonwear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Wheel condition stored on the wagon entity as the {@code tradewind_wagons:wheels} data attachment (saved with the entity under
 * {@code neoforge:attachments}, host-agnostic). Absent = new wheels.
 */
public final class WagonCondition {
    public record State(float wear, boolean broken) {
        static final State NEW = new State(0f, false);
        static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("wear").forGetter(State::wear),
                Codec.BOOL.fieldOf("broken").forGetter(State::broken)).apply(i, State::new));
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, WagonWearMod.MODID);
    public static final Supplier<AttachmentType<State>> WHEELS = ATTACHMENTS.register("wheels",
            () -> AttachmentType.builder(() -> State.NEW).serialize(State.CODEC).build());

    private WagonCondition() {}

    static void register(IEventBus modBus) { ATTACHMENTS.register(modBus); }

    private static State get(Entity wagon) {
        return wagon.hasData(WHEELS) ? wagon.getData(WHEELS) : State.NEW;
    }

    public static float wear(Entity wagon) { return get(wagon).wear(); }

    public static boolean broken(Entity wagon) { return get(wagon).broken(); }

    public static void set(Entity wagon, float wear, boolean broken) {
        wagon.setData(WHEELS, new State(wear, broken));
    }
}
