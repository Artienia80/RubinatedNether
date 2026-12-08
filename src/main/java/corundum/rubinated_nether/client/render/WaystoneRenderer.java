package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import corundum.rubinated_nether.content.blocks.entities.WaystoneBlockEntity;
import corundum.rubinated_nether.content.items.SextantItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WaystoneRenderer implements BlockEntityRenderer<WaystoneBlockEntity> {
	private final ItemRenderer itemRenderer;

	public WaystoneRenderer(BlockEntityRendererProvider.Context context) {
		this.itemRenderer = context.getItemRenderer();
	}

	@Override
	public void render(
			WaystoneBlockEntity blockEntity,
			float partialTick,
			PoseStack poseStack,
			MultiBufferSource bufferSource,
			int packedLight,
			int packedOverlay
	) {
		Item icon = blockEntity.getIcon();
		Level level = blockEntity.getLevel();
		if (icon == null || level == null) return;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		if (!(player.getMainHandItem().getItem() instanceof SextantItem) && !(player.getOffhandItem().getItem() instanceof SextantItem)) return;

		float age = level.getGameTime() + partialTick;
		float bob = Mth.sin(age / 10.0F) * 0.1F + 0.1F;
		int light = RealmLight.apply(LevelRenderer.getLightColor(level, blockEntity.getBlockPos().above()));

		poseStack.pushPose();
		poseStack.translate(0.5, 1.3 + bob, 0.5);
		poseStack.mulPose(Axis.YP.rotation(age / 20.0F));
		poseStack.scale(1.25F, 1.25F, 1.25F);
		this.itemRenderer.renderStatic(
				new ItemStack(icon),
				ItemDisplayContext.GROUND,
				light,
				OverlayTexture.NO_OVERLAY,
				poseStack,
				bufferSource,
				level,
				(int) blockEntity.getBlockPos().asLong()
		);
		poseStack.popPose();
	}
}
