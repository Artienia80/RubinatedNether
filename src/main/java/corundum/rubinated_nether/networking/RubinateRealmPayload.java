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

public record RubinateRealmPayload(BlockPos altar, ResourceKey<Level> dimension, long startTime, int duration) implements CustomPacketPayload {
    public static final Type<RubinateRealmPayload> TYPE = new Type<>(RubinatedNether.id("rubinate_realm"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RubinateRealmPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RubinateRealmPayload::altar,
            ResourceKey.streamCodec(Registries.DIMENSION), RubinateRealmPayload::dimension,
            ByteBufCodecs.VAR_LONG, RubinateRealmPayload::startTime,
            ByteBufCodecs.VAR_INT, RubinateRealmPayload::duration,
            RubinateRealmPayload::new);

    public static RubinateRealmPayload cancel(BlockPos altar, ResourceKey<Level> dimension) {
        return new RubinateRealmPayload(altar, dimension, 0L, 0);
    }

    public boolean isCancel() {
        return duration <= 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
