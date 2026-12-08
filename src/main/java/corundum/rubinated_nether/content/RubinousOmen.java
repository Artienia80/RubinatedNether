package corundum.rubinated_nether.content;

import corundum.rubinated_nether.content.blocks.entities.gearbox.GearboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RubinousOmen {
    public static final int TICKS_PER_BAD_OMEN_LEVEL = 18000;
    public static final double LINK_RADIUS = 32.0;
    public static final double PLAYER_SCAN_RADIUS = 64.0;
    private static final int MAX_LINKED_GEARBOXES = 64;

    private static final String DATA_KEY = "rubinated_nether_omen";
    private static final String KEY_EXPIRY = "Expiry";
    private static final String KEY_COUNT = "EssenceCount";
    private static final String KEY_STEP = "EssenceStep";
    private static final float[] ESSENCE_CHANCES = {0.25F, 0.50F, 0.75F, 1.00F};

    public record Omen(int duration, int amplifier) {
        public Omen max(Omen other) {
            if (other == null) return this;
            if (other.amplifier > amplifier) return other;
            if (other.amplifier == amplifier && other.duration > duration) return other;
            return this;
        }
    }

    private RubinousOmen() {
    }

    public static boolean isEligible(Player player) {
        return !player.isSpectator() && !player.isCreative();
    }

    public static List<Player> playersNear(ServerLevel level, BlockPos pos) {
        AABB box = AABB.ofSize(Vec3.atCenterOf(pos), PLAYER_SCAN_RADIUS * 2, PLAYER_SCAN_RADIUS * 2, PLAYER_SCAN_RADIUS * 2);
        return level.getEntitiesOfClass(Player.class, box, RubinousOmen::isEligible);
    }

    public static boolean hasOmen(Player player) {
        return player.hasEffect(RNEffects.RUBINOUS_OMEN);
    }

    public static boolean anyPlayerHasOmen(MinecraftServer server) {
        for (Player player : server.getPlayerList().getPlayers()) {
            if (hasOmen(player)) return true;
        }
        return false;
    }

    public static void give(Player player, int duration, int amplifier) {
        if (duration <= 0) return;
        MobEffectInstance current = player.getEffect(RNEffects.RUBINOUS_OMEN);
        if (current != null) {
            if (current.getAmplifier() > amplifier) return;
            if (current.getAmplifier() == amplifier && current.getDuration() >= duration) return;
        }
        player.addEffect(new MobEffectInstance(RNEffects.RUBINOUS_OMEN, duration, amplifier));
    }

    private static Omen convertBadOmen(Player player) {
        MobEffectInstance badOmen = player.getEffect(MobEffects.BAD_OMEN);
        if (badOmen == null) return null;
        int amplifier = badOmen.getAmplifier();
        int duration = TICKS_PER_BAD_OMEN_LEVEL * (amplifier + 1);
        player.removeEffect(MobEffects.BAD_OMEN);
        give(player, duration, amplifier);
        return new Omen(duration, amplifier);
    }

    /**
     * Converts every nearby Bad Omen into Rubinous Omen (same level) and returns the strongest Rubinous Omen
     * found around the gearbox, or null when nobody nearby has either effect.
     */
    public static Omen detectAndConvert(ServerLevel level, BlockPos pos) {
        Omen best = null;
        boolean converted = false;
        for (Player player : playersNear(level, pos)) {
            if (player.hasEffect(MobEffects.BAD_OMEN)) {
                Omen omen = convertBadOmen(player);
                if (omen != null) best = omen.max(best);
                converted = true;
            }
            MobEffectInstance rubinous = player.getEffect(RNEffects.RUBINOUS_OMEN);
            if (rubinous != null) {
                Omen omen = new Omen(rubinous.getDuration(), rubinous.getAmplifier());
                best = omen.max(best);
            }
        }
        if (converted) {
            level.playSound(null, pos, SoundEvents.TRIAL_SPAWNER_OMINOUS_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return best;
    }

    /**
     * Makes the gearbox at origin rubinous, gives Rubinous Omen to every player each reached gearbox detects,
     * and spreads to any gearbox within LINK_RADIUS of a rubinous one.
     */
    public static void propagate(ServerLevel level, BlockPos origin, Omen omen) {
        if (omen == null || omen.duration() <= 0) return;
        long until = level.getGameTime() + omen.duration();
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && visited.size() <= MAX_LINKED_GEARBOXES) {
            BlockPos current = queue.poll();
            if (level.getBlockEntity(current) instanceof GearboxBlockEntity gearbox) {
                gearbox.setRubinousUntil(until, omen.amplifier());
            }
            for (Player player : playersNear(level, current)) {
                give(player, omen.duration(), omen.amplifier());
            }
            for (BlockPos other : nearbyGearboxes(level, current, LINK_RADIUS)) {
                if (visited.add(other)) queue.add(other);
            }
        }
    }

    public static void recordBronzeDeath(ServerLevel level, LivingEntity bronze, UUID killer) {
        for (BlockPos pos : nearbyGearboxes(level, bronze.blockPosition(), PLAYER_SCAN_RADIUS)) {
            if (level.getBlockEntity(pos) instanceof GearboxBlockEntity gearbox) {
                gearbox.onBronzeKilled(bronze.getUUID(), killer, bronze.position());
            }
        }
    }

    /**
     * Rolls the essence chance for a player who just cleared a gearbox wave. Chance climbs 25/50/75/100% on
     * misses and resets to 25% after a spawn. A player may only have (omen level) essences per omen duration.
     */
    public static boolean rollEssence(ServerLevel level, Player player) {
        MobEffectInstance omen = player.getEffect(RNEffects.RUBINOUS_OMEN);
        if (omen == null) return false;

        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY)) root.put(DATA_KEY, new CompoundTag());
        CompoundTag data = root.getCompound(DATA_KEY);

        long now = level.getGameTime();
        if (data.getLong(KEY_EXPIRY) < now) {
            data.putInt(KEY_COUNT, 0);
            data.putInt(KEY_STEP, 0);
        }
        data.putLong(KEY_EXPIRY, omen.isInfiniteDuration() ? Long.MAX_VALUE : now + omen.getDuration());

        int cap = omen.getAmplifier() + 1;
        int count = data.getInt(KEY_COUNT);
        if (count >= cap) return false;

        int step = Math.max(0, Math.min(data.getInt(KEY_STEP), ESSENCE_CHANCES.length - 1));
        if (level.getRandom().nextFloat() < ESSENCE_CHANCES[step]) {
            data.putInt(KEY_COUNT, count + 1);
            data.putInt(KEY_STEP, 0);
            return true;
        }
        data.putInt(KEY_STEP, Math.min(step + 1, ESSENCE_CHANCES.length - 1));
        return false;
    }

    public static List<BlockPos> nearbyGearboxes(ServerLevel level, BlockPos center, double radius) {
        List<BlockPos> found = new ArrayList<>();
        int r = (int) Math.ceil(radius);
        double radiusSqr = radius * radius;
        int minChunkX = (center.getX() - r) >> 4;
        int maxChunkX = (center.getX() + r) >> 4;
        int minChunkZ = (center.getZ() - r) >> 4;
        int maxChunkZ = (center.getZ() + r) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
                    if (be instanceof GearboxBlockEntity
                            && be.getBlockPos().distSqr(center) <= radiusSqr) {
                        found.add(be.getBlockPos());
                    }
                }
            }
        }
        return found;
    }
}
