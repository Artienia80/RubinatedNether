package corundum.rubinated_nether.content.dowsing;

import com.mojang.datafixers.util.Pair;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.world.structures.shrine.RubinationShrineStructure;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class DowsingServerHandler {
    private static final Map<UUID, Optional<BlockPos>> TRACKED = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        UUID id = player.getUUID();

        if (!DowsingRods.isHolding(player)) {
            if (TRACKED.remove(id) != null) {
                broadcast(player, Optional.empty());
            }
            return;
        }

        boolean tracked = TRACKED.containsKey(id);
        if (!tracked) {
            RNAdvancementAwards.award(player, "dowsing", "dowsing");
        }
        if (tracked && player.tickCount % DowsingRods.SEARCH_INTERVAL != 0) {
            return;
        }

        Optional<BlockPos> result = findTarget(player.serverLevel(), player.blockPosition());

        TRACKED.put(id, result);
        broadcast(player, result);
    }

    private static Optional<BlockPos> findTarget(ServerLevel level, BlockPos origin) {
        if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            return Optional.empty();
        }

        Optional<HolderSet.Named<Structure>> targets = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(DowsingRods.TARGETS);
        if (targets.isEmpty()) {
            return Optional.empty();
        }

        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, targets.get(), origin, DowsingRods.SEARCH_RADIUS, false);

        return found == null ? Optional.empty() : Optional.of(aimPoint(level, found.getFirst(), found.getSecond().value()));
    }

    private static BlockPos aimPoint(ServerLevel level, BlockPos located, Structure structure) {
        if (!(structure instanceof RubinationShrineStructure)) {
            return located;
        }

        StructureStart start = level.getChunk(
                SectionPos.blockToSectionCoord(located.getX()),
                SectionPos.blockToSectionCoord(located.getZ()),
                ChunkStatus.STRUCTURE_STARTS
        ).getStartForStructure(structure);

        if (start == null || !start.isValid()) {
            return located;
        }

        BoundingBox entrance = start.getPieces().get(0).getBoundingBox();

        return new BlockPos(
                entrance.minX() + entrance.getXSpan() / 2,
                entrance.maxY(),
                entrance.minZ() + entrance.getZSpan() / 2
        );
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer observer) {
            Optional<BlockPos> current = TRACKED.get(target.getUUID());
            if (current != null) {
                PacketDistributor.sendToPlayer(observer, payload(target, current));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        TRACKED.remove(event.getEntity().getUUID());
    }

    private static void broadcast(ServerPlayer player, Optional<BlockPos> target) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload(player, target));
    }

    private static DowsingTargetPayload payload(ServerPlayer player, Optional<BlockPos> target) {
        return new DowsingTargetPayload(player.getId(), target.isPresent(), target.orElse(BlockPos.ZERO));
    }
}
