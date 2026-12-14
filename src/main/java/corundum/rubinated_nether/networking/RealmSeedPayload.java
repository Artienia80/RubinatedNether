package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RealmSeedPayload(long seed) implements CustomPacketPayload {
    public static final Type<RealmSeedPayload> TYPE = new Type<>(RubinatedNether.id("realm_seed"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RealmSeedPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, RealmSeedPayload::seed,
            RealmSeedPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
