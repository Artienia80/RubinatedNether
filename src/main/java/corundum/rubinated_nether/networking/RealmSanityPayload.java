package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RealmSanityPayload(int points) implements CustomPacketPayload {
    public static final Type<RealmSanityPayload> TYPE = new Type<>(RubinatedNether.id("realm_sanity"));
    public static final StreamCodec<ByteBuf, RealmSanityPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(RealmSanityPayload::new, RealmSanityPayload::points);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
