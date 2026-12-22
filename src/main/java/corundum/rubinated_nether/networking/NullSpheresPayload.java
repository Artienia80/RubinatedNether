package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record NullSpheresPayload(long[] positions) implements CustomPacketPayload {
    public static final Type<NullSpheresPayload> TYPE = new Type<>(RubinatedNether.id("null_spheres"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NullSpheresPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeLongArray(payload.positions()),
            buf -> new NullSpheresPayload(buf.readLongArray()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
