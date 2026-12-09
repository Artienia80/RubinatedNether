package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RealmAnchorsPayload(long[] positions) implements CustomPacketPayload {
    public static final Type<RealmAnchorsPayload> TYPE = new Type<>(RubinatedNether.id("realm_anchors"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RealmAnchorsPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeLongArray(payload.positions()),
            buf -> new RealmAnchorsPayload(buf.readLongArray()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
