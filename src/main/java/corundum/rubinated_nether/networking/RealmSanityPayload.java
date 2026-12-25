package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RealmSanityPayload(int full, int empty, boolean exposed) implements CustomPacketPayload {
    public static final Type<RealmSanityPayload> TYPE = new Type<>(RubinatedNether.id("realm_sanity"));
    public static final RealmSanityPayload HIDDEN = new RealmSanityPayload(-1, 0, false);
    public static final StreamCodec<ByteBuf, RealmSanityPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RealmSanityPayload::full,
            ByteBufCodecs.VAR_INT, RealmSanityPayload::empty,
            ByteBufCodecs.BOOL, RealmSanityPayload::exposed,
            RealmSanityPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
