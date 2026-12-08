package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MusicBoxStopPayload(int entityId) implements CustomPacketPayload {
    public static final Type<MusicBoxStopPayload> TYPE = new Type<>(RubinatedNether.id("music_box_stop"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MusicBoxStopPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MusicBoxStopPayload::entityId,
            MusicBoxStopPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
