package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.content.world.MagmaRubySeeder;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/** The spawn step comes after all neighbouring chunks have placed their features, so no magma arrives later. */
@Mixin(ChunkStatusTasks.class)
public abstract class ChunkStatusTasksMixin {

	@Inject(method = "generateSpawn", at = @At("HEAD"))
	private static void rubinated_nether$seedMagmaRubies(WorldGenContext context, ChunkStep step,
			StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk,
			CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
		// same guard as vanilla spawning: chunks from older versions are left alone
		if (context.level().dimension() == Level.NETHER && !chunk.isUpgrading()) {
			MagmaRubySeeder.seed(chunk, context.level().getSeed());
		}
	}
}
