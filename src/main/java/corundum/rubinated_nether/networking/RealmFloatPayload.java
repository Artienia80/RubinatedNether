package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RealmFloatPayload(boolean floating) implements CustomPacketPayload {
    public static final Type<RealmFloatPayload> TYPE = new Type<>(RubinatedNether.id("realm_float"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RealmFloatPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RealmFloatPayload::floating,
            RealmFloatPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
