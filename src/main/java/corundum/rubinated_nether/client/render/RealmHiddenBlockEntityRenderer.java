package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class RealmHiddenBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
	private final BlockEntityRenderer<T> delegate;

	public RealmHiddenBlockEntityRenderer(BlockEntityRenderer<T> delegate) {
		this.delegate = delegate;
	}

	@Override
	public void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		if (RubinateRealmRenderer.isWorldBlockEntityHidden(blockEntity) && !RealmImmunity.isBlockImmune(blockEntity.getBlockState())) return;
		this.delegate.render(blockEntity, partialTick, poseStack, bufferSource, RealmLight.apply(packedLight), packedOverlay);
	}

	@Override
	public boolean shouldRenderOffScreen(T blockEntity) {
		return this.delegate.shouldRenderOffScreen(blockEntity);
	}

	@Override
	public int getViewDistance() {
		return this.delegate.getViewDistance();
	}

	@Override
	public boolean shouldRender(T blockEntity, Vec3 cameraPos) {
		return (!RubinateRealmRenderer.isActive() || RealmImmunity.isBlockImmune(blockEntity.getBlockState())) && this.delegate.shouldRender(blockEntity, cameraPos);
	}

	public AABB getRenderBoundingBox(T blockEntity) {
		return this.delegate.getRenderBoundingBox(blockEntity);
	}

	private static Map<BlockEntityType<?>, BlockEntityRenderer<?>> handled;

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void refresh() {
		BlockEntityRenderDispatcher dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
		Map<BlockEntityType<?>, BlockEntityRenderer<?>> current = dispatcher.renderers;
		if (current == handled) return;
		Map<BlockEntityType<?>, BlockEntityRenderer<?>> wrapped = new HashMap<>();
		for (Map.Entry<BlockEntityType<?>, BlockEntityRenderer<?>> entry : current.entrySet()) {
			BlockEntityRenderer<?> renderer = entry.getValue();
			boolean keep = renderer instanceof RealmHiddenBlockEntityRenderer;
			wrapped.put(entry.getKey(), keep ? renderer : new RealmHiddenBlockEntityRenderer(renderer));
		}
		dispatcher.renderers = wrapped;
		handled = wrapped;
	}
}
