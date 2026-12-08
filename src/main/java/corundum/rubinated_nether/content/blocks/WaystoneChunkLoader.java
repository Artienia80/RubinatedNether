package corundum.rubinated_nether.content.blocks;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.world.chunk.TicketController;

public final class WaystoneChunkLoader {
    public static final TicketController CONTROLLER = new TicketController(RubinatedNether.id("waystones"));

    private WaystoneChunkLoader() {
    }

    public static void load(ServerLevel level, BlockPos pos) {
        CONTROLLER.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, true, false);
    }

    public static void unload(ServerLevel level, BlockPos pos) {
        CONTROLLER.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, false, false);
    }
}
