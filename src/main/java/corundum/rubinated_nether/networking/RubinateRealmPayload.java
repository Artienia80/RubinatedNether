package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record RubinateRealmPayload(BlockPos altar, ResourceKey<Level> dimension, long startTime, int duration, int mode, int sound) implements CustomPacketPayload {
    public static final int MODE_RITUAL = 0;
    public static final int MODE_HOLD = 1;
    public static final int MODE_COLLAPSE = 2;
    public static final int MODE_RESET = 4;
    public static final int MODE_ENTER = 5;
    public static final int COLLAPSE_DURATION = 31;
    public static final int SOUND_NONE = 0;
    public static final int SOUND_SMALL = 1;
    public static final int SOUND_GRAND = 2;

    public static final Type<RubinateRealmPayload> TYPE = new Type<>(RubinatedNether.id("rubinate_realm"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RubinateRealmPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RubinateRealmPayload::altar,
            ResourceKey.streamCodec(Registries.DIMENSION), RubinateRealmPayload::dimension,
            ByteBufCodecs.VAR_LONG, RubinateRealmPayload::startTime,
            ByteBufCodecs.VAR_INT, RubinateRealmPayload::duration,
            ByteBufCodecs.VAR_INT, RubinateRealmPayload::mode,
            ByteBufCodecs.VAR_INT, RubinateRealmPayload::sound,
            RubinateRealmPayload::new);

    public RubinateRealmPayload(BlockPos altar, ResourceKey<Level> dimension, long startTime, int duration) {
        this(altar, dimension, startTime, duration, MODE_RITUAL, SOUND_NONE);
    }

    public static RubinateRealmPayload cancel(BlockPos altar, ResourceKey<Level> dimension) {
        return new RubinateRealmPayload(altar, dimension, 0L, 0, MODE_RITUAL, SOUND_NONE);
    }

    /** Realm held indefinitely in stage A (an essence sits on the altar). */
    public static RubinateRealmPayload hold(BlockPos altar, ResourceKey<Level> dimension, long startTime) {
        return new RubinateRealmPayload(altar, dimension, startTime, Integer.MAX_VALUE, MODE_HOLD, SOUND_NONE);
    }

    public static RubinateRealmPayload enter(BlockPos altar, ResourceKey<Level> dimension, long startTime, int sound) {
        return new RubinateRealmPayload(altar, dimension, startTime, Integer.MAX_VALUE, MODE_ENTER, sound);
    }

    /** Plays the breaking animation from whatever the realm currently looks like. */
    public static RubinateRealmPayload collapse(BlockPos altar, ResourceKey<Level> dimension, long startTime) {
        return new RubinateRealmPayload(altar, dimension, startTime, COLLAPSE_DURATION, MODE_COLLAPSE, SOUND_NONE);
    }

    public static RubinateRealmPayload exit(BlockPos altar, ResourceKey<Level> dimension, long startTime, int sound) {
        return new RubinateRealmPayload(altar, dimension, startTime, COLLAPSE_DURATION, MODE_COLLAPSE, sound);
    }

    public static RubinateRealmPayload reset() {
        return new RubinateRealmPayload(BlockPos.ZERO, Level.OVERWORLD, 0L, 0, MODE_RESET, SOUND_NONE);
    }

    public RubinateRealmPayload withSound(int sound) {
        return new RubinateRealmPayload(altar, dimension, startTime, duration, mode, sound);
    }

    public boolean isCancel() {
        return duration <= 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
