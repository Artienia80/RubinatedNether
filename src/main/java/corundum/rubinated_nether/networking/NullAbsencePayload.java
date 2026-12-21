package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record NullAbsencePayload() implements CustomPacketPayload {
    public static final Type<NullAbsencePayload> TYPE = new Type<>(RubinatedNether.id("null_absence"));
    public static final StreamCodec<ByteBuf, NullAbsencePayload> CODEC = StreamCodec.unit(new NullAbsencePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
