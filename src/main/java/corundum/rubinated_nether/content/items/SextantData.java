package corundum.rubinated_nether.content.items;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record SextantData(List<GlobalPos> bound, int selected, boolean tracking) {
    public static final int MAX_BOUND = 6;
    public static final SextantData EMPTY = new SextantData(List.of(), 0, false);

    public static final Codec<SextantData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.listOf().optionalFieldOf("bound", List.of()).forGetter(SextantData::bound),
            Codec.INT.optionalFieldOf("selected", 0).forGetter(SextantData::selected),
            Codec.BOOL.optionalFieldOf("tracking", false).forGetter(SextantData::tracking)
    ).apply(instance, SextantData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SextantData> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC.apply(ByteBufCodecs.list()), SextantData::bound,
            ByteBufCodecs.VAR_INT, SextantData::selected,
            ByteBufCodecs.BOOL, SextantData::tracking,
            SextantData::new
    );

    public Optional<GlobalPos> selectedPos() {
        if (this.selected < 0 || this.selected >= this.bound.size()) {
            return Optional.empty();
        }
        return Optional.of(this.bound.get(this.selected));
    }

    public boolean canBind(GlobalPos pos) {
        return this.bound.contains(pos) || this.bound.size() < MAX_BOUND;
    }

    public SextantData bind(GlobalPos pos) {
        if (!this.canBind(pos)) {
            return this;
        }
        List<GlobalPos> list = new ArrayList<>(this.bound);
        int index = list.indexOf(pos);
        if (index < 0) {
            list.add(pos);
            index = list.size() - 1;
        }
        return new SextantData(List.copyOf(list), index, this.tracking);
    }

    public SextantData withTracking(boolean tracking) {
        return new SextantData(this.bound, this.selected, tracking && this.selectedPos().isPresent());
    }

    public SextantData next() {
        if (this.bound.size() < 2) {
            return this;
        }
        return new SextantData(this.bound, (this.selected + 1) % this.bound.size(), this.tracking);
    }

    public SextantData without(int index) {
        if (index < 0 || index >= this.bound.size()) {
            return this;
        }
        List<GlobalPos> list = new ArrayList<>(this.bound);
        list.remove(index);
        if (list.isEmpty()) {
            return EMPTY;
        }
        if (index == this.selected) {
            return new SextantData(List.copyOf(list), 0, false);
        }
        int selected = index < this.selected ? this.selected - 1 : this.selected;
        return new SextantData(List.copyOf(list), selected, this.tracking);
    }
}
