package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SextantCyclePayload() implements CustomPacketPayload {
    public static final Type<SextantCyclePayload> TYPE = new Type<>(RubinatedNether.id("sextant_cycle"));
    public static final StreamCodec<ByteBuf, SextantCyclePayload> CODEC = StreamCodec.unit(new SextantCyclePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
