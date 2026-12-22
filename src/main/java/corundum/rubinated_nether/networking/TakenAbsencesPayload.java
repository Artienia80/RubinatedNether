package corundum.rubinated_nether.networking;

import corundum.rubinated_nether.RubinatedNether;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TakenAbsencesPayload(long[] cells) implements CustomPacketPayload {
    public static final Type<TakenAbsencesPayload> TYPE = new Type<>(RubinatedNether.id("taken_absences"));
    public static final StreamCodec<ByteBuf, TakenAbsencesPayload> CODEC = ByteBufCodecs.VAR_LONG
            .apply(ByteBufCodecs.list())
            .map(list -> new TakenAbsencesPayload(list.stream().mapToLong(Long::longValue).toArray()),
                    payload -> java.util.Arrays.stream(payload.cells()).boxed().toList());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
