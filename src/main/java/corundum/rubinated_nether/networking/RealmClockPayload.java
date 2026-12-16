package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RealmClockPayload(long offset) implements CustomPacketPayload {
    public static final Type<RealmClockPayload> TYPE = new Type<>(RubinatedNether.id("realm_clock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RealmClockPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, RealmClockPayload::offset,
            RealmClockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
