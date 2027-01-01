package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.ScoricottaFireBlock;
import corundum.rubinated_nether.event.ScoricottaFireColorHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class ScoricottaFireOverlay {
	private static final Map<Entity, DyeColor> BURNING = new WeakHashMap<>();

	private static final ResourceLocation FLAME_0 = sprite("fire_0");
	private static final ResourceLocation FLAME_1 = sprite("fire_1");
	private static final ResourceLocation CORE_0 = sprite("core_0");
	private static final ResourceLocation CORE_1 = sprite("core_1");

	private static ResourceLocation sprite(String name) {
		return ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "block/scoricotta_fire/" + name);
	}

	private static TextureAtlasSprite atlasSprite(ResourceLocation location) {
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(location);
	}

	@Nullable
	public static DyeColor colorOf(Entity entity) {
		return BURNING.get(entity);
	}

	@SubscribeEvent
	public static void onEntityTick(EntityTickEvent.Post event) {
		Entity entity = event.getEntity();
		if (!entity.level().isClientSide) {
			return;
		}
		DyeColor scoria = null;
		boolean otherFire = false;
		for (BlockPos pos : BlockPos.betweenClosed(
				BlockPos.containing(entity.getBoundingBox().minX + 1.0E-6, entity.getBoundingBox().minY + 1.0E-6, entity.getBoundingBox().minZ + 1.0E-6),
				BlockPos.containing(entity.getBoundingBox().maxX - 1.0E-6, entity.getBoundingBox().maxY - 1.0E-6, entity.getBoundingBox().maxZ - 1.0E-6))) {
			BlockState state = entity.level().getBlockState(pos);
			FluidState fluid = state.getFluidState();
			if (state.is(RNBlocks.SCORICOTTA_FIRE.get())) {
				DyeColor color = ScoricottaFireBlock.colorBelow(entity.level(), pos);
				if (color != null) {
					scoria = color;
				}
			} else if (state.getBlock() instanceof BaseFireBlock || fluid.is(FluidTags.LAVA)) {
				otherFire = true;
			}
		}
		if (scoria != null) {
			BURNING.put(entity, scoria);
		} else if (otherFire || !entity.isOnFire()) {
			BURNING.remove(entity);
		}
	}

	public static void renderEntityFlame(PoseStack poseStack, MultiBufferSource buffer, Entity entity, Quaternionf quaternion, DyeColor color) {
		int flame = ScoricottaFireColorHandler.flameColor(color);
		int core = ScoricottaFireColorHandler.coreColor(color);
		poseStack.pushPose();
		float scale = entity.getBbWidth() * 1.4F;
		poseStack.scale(scale, scale, scale);
		float halfWidth = 0.5F;
		float height = entity.getBbHeight() / scale;
		float y = 0.0F;
		poseStack.mulPose(quaternion);
		poseStack.translate(0.0F, 0.0F, 0.3F - (float) ((int) height) * 0.02F);
		float z = 0.0F;
		PoseStack.Pose pose = poseStack.last();
		for (int i = 0; height > 0.0F; i++) {
			boolean even = i % 2 == 0;
			boolean mirrored = i / 2 % 2 == 0;
			flameQuad(pose, buffer.getBuffer(Sheets.cutoutBlockSheet()), atlasSprite(even ? FLAME_0 : FLAME_1), mirrored, halfWidth, y, z, flame);
			flameQuad(pose, buffer.getBuffer(Sheets.translucentCullBlockSheet()), atlasSprite(even ? CORE_0 : CORE_1), mirrored, halfWidth, y, z + 0.001F, core);
			height -= 0.45F;
			y -= 0.45F;
			halfWidth *= 0.9F;
			z -= 0.03F;
		}
		poseStack.popPose();
	}

	private static void flameQuad(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, boolean mirrored, float halfWidth, float y, float z, int color) {
		float u0 = mirrored ? sprite.getU1() : sprite.getU0();
		float u1 = mirrored ? sprite.getU0() : sprite.getU1();
		float v0 = sprite.getV0();
		float v1 = sprite.getV1();
		flameVertex(pose, consumer, -halfWidth, -y, z, u1, v1, color);
		flameVertex(pose, consumer, halfWidth, -y, z, u0, v1, color);
		flameVertex(pose, consumer, halfWidth, 1.4F - y, z, u0, v0, color);
		flameVertex(pose, consumer, -halfWidth, 1.4F - y, z, u1, v0, color);
	}

	private static void flameVertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, float u, float v, int color) {
		consumer.addVertex(pose, x, y, z)
				.setColor(color)
				.setUv(u, v)
				.setUv1(0, 10)
				.setLight(240)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onRenderFireOverlay(RenderBlockScreenEffectEvent event) {
		if (event.getOverlayType() != RenderBlockScreenEffectEvent.OverlayType.FIRE) {
			return;
		}
		DyeColor color = colorOf(event.getPlayer());
		if (color == null) {
			return;
		}
		event.setCanceled(true);

		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.depthFunc(519);
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		screenLayer(event.getPoseStack(), atlasSprite(FLAME_1), ScoricottaFireColorHandler.flameColor(color));
		screenLayer(event.getPoseStack(), atlasSprite(CORE_1), ScoricottaFireColorHandler.coreColor(color));
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
		RenderSystem.depthFunc(515);
	}

	private static void screenLayer(PoseStack poseStack, TextureAtlasSprite sprite, int color) {
		RenderSystem.setShaderTexture(0, sprite.atlasLocation());
		float uMiddle = (sprite.getU0() + sprite.getU1()) / 2.0F;
		float vMiddle = (sprite.getV0() + sprite.getV1()) / 2.0F;
		float shrink = sprite.uvShrinkRatio();
		float u0 = Mth.lerp(shrink, sprite.getU0(), uMiddle);
		float u1 = Mth.lerp(shrink, sprite.getU1(), uMiddle);
		float v0 = Mth.lerp(shrink, sprite.getV0(), vMiddle);
		float v1 = Mth.lerp(shrink, sprite.getV1(), vMiddle);
		int tint = (color & 0x00FFFFFF) | (230 << 24);

		for (int side = -1; side <= 1; side += 2) {
			poseStack.pushPose();
			poseStack.translate(-side * 0.24F, -0.3F, 0.0F);
			poseStack.mulPose(Axis.YP.rotationDegrees(side * 10.0F));
			Matrix4f matrix = poseStack.last().pose();
			BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			builder.addVertex(matrix, -0.5F, -0.5F, -0.5F).setUv(u1, v1).setColor(tint);
			builder.addVertex(matrix, 0.5F, -0.5F, -0.5F).setUv(u0, v1).setColor(tint);
			builder.addVertex(matrix, 0.5F, 0.5F, -0.5F).setUv(u0, v0).setColor(tint);
			builder.addVertex(matrix, -0.5F, 0.5F, -0.5F).setUv(u1, v0).setColor(tint);
			BufferUploader.drawWithShader(builder.buildOrThrow());
			poseStack.popPose();
		}
	}
}
