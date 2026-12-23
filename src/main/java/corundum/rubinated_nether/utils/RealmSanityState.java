package corundum.rubinated_nether.utils;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record RealmSanityState(int full, int empty, int insideTicks, int outsideTicks, int cooldown) {
    public static final int ICONS = 10;
    public static final int DAMAGE_COOLDOWN = 2400;
    public static final RealmSanityState RESTED = new RealmSanityState(ICONS, 0, 0, 0, 0);
    public static final Codec<RealmSanityState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("full").forGetter(RealmSanityState::full),
            Codec.INT.fieldOf("empty").forGetter(RealmSanityState::empty),
            Codec.INT.fieldOf("inside_ticks").forGetter(RealmSanityState::insideTicks),
            Codec.INT.fieldOf("outside_ticks").forGetter(RealmSanityState::outsideTicks),
            Codec.INT.optionalFieldOf("cooldown", 0).forGetter(RealmSanityState::cooldown)
    ).apply(instance, RealmSanityState::new));

    public static RealmSanityState of(int value) {
        int clamped = Math.max(-ICONS, Math.min(ICONS, value));
        return new RealmSanityState(Math.max(clamped, 0), Math.max(-clamped, 0), 0, 0, 0);
    }

    public int value() {
        return full - empty;
    }

    public int half() {
        return ICONS - full - empty;
    }

    public boolean isSpent() {
        return empty >= ICONS;
    }

    public RealmSanityState damaged() {
        if (full > 0) return new RealmSanityState(full - 1, empty, 0, 0, DAMAGE_COOLDOWN);
        if (half() > 0) return new RealmSanityState(full, empty + 1, 0, 0, DAMAGE_COOLDOWN);
        return this;
    }

    public RealmSanityState recoverInside(int interval) {
        if (cooldown > 0) return cooledDown();
        if (half() <= 0) return new RealmSanityState(full, empty, 0, outsideTicks, 0);
        if (insideTicks + 1 < interval) return new RealmSanityState(full, empty, insideTicks + 1, outsideTicks, 0);
        return new RealmSanityState(full + 1, empty, 0, outsideTicks, 0);
    }

    public RealmSanityState recoverOutside(int interval) {
        if (full >= ICONS) return RESTED;
        if (cooldown > 0) return cooledDown();
        if (outsideTicks + 1 < interval) return new RealmSanityState(full, empty, insideTicks, outsideTicks + 1, 0);
        if (empty > 0) return new RealmSanityState(full, empty - 1, insideTicks, 0, 0);
        return new RealmSanityState(full + 1, empty, insideTicks, 0, 0);
    }

    private RealmSanityState cooledDown() {
        return new RealmSanityState(full, empty, insideTicks, outsideTicks, cooldown - 1);
    }
}
