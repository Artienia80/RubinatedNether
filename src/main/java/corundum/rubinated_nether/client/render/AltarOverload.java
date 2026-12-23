package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.RubinatedCofferBlock;
import corundum.rubinated_nether.content.blocks.entities.CofferBlockEntity;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class AltarOverload {
    private static final float RADIUS = 16.0F;
    private static final float MAX_DARKNESS = 0.95F;
    private static final float EASE = 0.08F;
    private static final double SHAKE_RANGE = 24.0;
    private static final float SHAKE_DEGREES = 0.6F;
    private static final float GLOW_SCALE = 1.002F;
    private static final int GLOW_RADIUS = 24;

    private static final class Altar {
        float target;
        float current;
        float previous;
        boolean tearing;
        long seen;
        long scanned = Long.MIN_VALUE;
        final List<Glow> glows = new ArrayList<>();
    }

    private record Glow(BlockPos pos, List<BakedQuad> quads, boolean fluid) {
    }

    private static final Map<BlockPos, Altar> ALTARS = new HashMap<>();
    private static Level world;
    private static ShaderInstance shader;
    private static RenderTarget depth;

    private AltarOverload() {
    }

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    public static void report(Level level, BlockPos pos, int charge) {
        if (level != world) {
            ALTARS.clear();
            world = level;
        }
        int cost = RNConfig.altarRubinationCost;
        float start = cost * 1.5F;
        float progress = cost <= 0 ? 0.0F : Math.clamp((charge - start) / (cost * 2.0F - start), 0.0F, 1.0F);
        Altar altar = ALTARS.get(pos);
        if (altar == null) {
            if (progress <= 0.0F) return;
            altar = new Altar();
            ALTARS.put(pos.immutable(), altar);
        }
        altar.target = progress * MAX_DARKNESS;
        altar.tearing = progress >= 1.0F;
        altar.seen = level.getGameTime();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ALTARS.clear();
        world = null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        if (mc.level != world) {
            ALTARS.clear();
            world = mc.level;
            return;
        }
        long now = mc.level.getGameTime();
        Iterator<Map.Entry<BlockPos, Altar>> iterator = ALTARS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, Altar> entry = iterator.next();
            Altar altar = entry.getValue();
            if (now - altar.seen > 5L) {
                altar.target = 0.0F;
                altar.tearing = false;
            }
            altar.previous = altar.current;
            altar.current += (altar.target - altar.current) * EASE;
            if (altar.target <= 0.0F && altar.current < 0.005F) {
                iterator.remove();
                continue;
            }
            if (altar.scanned == Long.MIN_VALUE || now - altar.scanned >= 10L) {
                altar.scanned = now;
                collectGlows(mc, entry.getKey(), altar.glows);
            }
            if (altar.tearing && !RubinateRealmRenderer.isActive()) {
                rumble(mc.level, entry.getKey(), now);
            }
        }
    }

    private static void collectGlows(Minecraft mc, BlockPos center, List<Glow> glows) {
        glows.clear();
        ClientLevel level = mc.level;
        RandomSource random = RandomSource.create();
        Map<BlockState, Boolean> layered = new IdentityHashMap<>();
        for (BlockPos cursor : BlockPos.betweenClosed(
                center.offset(-GLOW_RADIUS, -GLOW_RADIUS, -GLOW_RADIUS),
                center.offset(GLOW_RADIUS, GLOW_RADIUS, GLOW_RADIUS))) {
            if (cursor.distSqr(center) > GLOW_RADIUS * GLOW_RADIUS) continue;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir() || buried(level, cursor)) continue;
            BlockPos pos = cursor.immutable();
            FluidState fluid = state.getFluidState();
            boolean glowingFluid = !fluid.isEmpty() && fluid.createLegacyBlock().getLightEmission(level, pos) > 0;
            if (state.getRenderShape() != RenderShape.MODEL) {
                if (state.getBlock() instanceof RubinatedCofferBlock || glowingFluid) {
                    glows.add(new Glow(pos, List.of(), glowingFluid));
                }
                continue;
            }
            BakedModel model = mc.getBlockRenderer().getBlockModel(state);
            boolean hasLayer = layered.computeIfAbsent(state, key -> hasEmissiveQuads(model, key, random));
            boolean whole = !hasLayer && (state.getLightEmission(level, pos) > 0 || state.emissiveRendering(level, pos));
            List<BakedQuad> quads = new ArrayList<>();
            if (hasLayer || whole) {
                ModelData data = model.getModelData(level, pos, state, level.getModelData(pos));
                for (int side = 0; side <= Direction.values().length; side++) {
                    Direction cull = side < Direction.values().length ? Direction.values()[side] : null;
                    if (cull != null && !Block.shouldRenderFace(state, level, pos, cull, pos.relative(cull))) continue;
                    random.setSeed(state.getSeed(pos));
                    for (BakedQuad quad : model.getQuads(state, cull, random, data, null)) {
                        if (whole || isEmissive(quad)) quads.add(quad);
                    }
                }
            }
            if (!quads.isEmpty() || glowingFluid) glows.add(new Glow(pos, quads, glowingFluid));
        }
    }

    private static boolean buried(ClientLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos near = pos.relative(direction);
            if (!level.getBlockState(near).isSolidRender(level, near)) return false;
        }
        return true;
    }

    private static boolean hasEmissiveQuads(BakedModel model, BlockState state, RandomSource random) {
        for (int side = 0; side <= Direction.values().length; side++) {
            Direction cull = side < Direction.values().length ? Direction.values()[side] : null;
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, cull, random, ModelData.EMPTY, null)) {
                if (isEmissive(quad)) return true;
            }
        }
        return false;
    }

    private static boolean isEmissive(BakedQuad quad) {
        String name = quad.getSprite().contents().name().getPath();
        return name.endsWith("_e") || name.endsWith("_emissive") || quad.getVertices()[IQuadTransformer.UV2] != 0;
    }

    private static void drawFluid(Minecraft mc, PoseStack pose, VertexConsumer consumer, BlockPos pos) {
        ClientLevel level = mc.level;
        FluidState fluid = level.getBlockState(pos).getFluidState();
        if (fluid.isEmpty()) return;
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
        TextureAtlasSprite sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(extensions.getStillTexture(fluid, level, pos));
        int color = extensions.getTintColor(fluid, level, pos);
        float height = fluid.getHeight(level, pos);
        for (Direction face : Direction.values()) {
            if (level.getBlockState(pos.relative(face)).getFluidState().getType().isSame(fluid.getType())) continue;
            float[][] corners = switch (face) {
                case UP -> new float[][]{{0, height, 0}, {0, height, 1}, {1, height, 1}, {1, height, 0}};
                case DOWN -> new float[][]{{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}};
                case NORTH -> new float[][]{{1, height, 0}, {1, 0, 0}, {0, 0, 0}, {0, height, 0}};
                case SOUTH -> new float[][]{{0, height, 1}, {0, 0, 1}, {1, 0, 1}, {1, height, 1}};
                case WEST -> new float[][]{{0, height, 0}, {0, 0, 0}, {0, 0, 1}, {0, height, 1}};
                case EAST -> new float[][]{{1, height, 1}, {1, 0, 1}, {1, 0, 0}, {1, height, 0}};
            };
            for (int i = 0; i < 4; i++) {
                consumer.addVertex(pose.last(), corners[i][0], corners[i][1], corners[i][2])
                        .setColor(color)
                        .setUv(i < 2 ? sprite.getU0() : sprite.getU1(), i == 0 || i == 3 ? sprite.getV0() : sprite.getV1())
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT)
                        .setNormal(pose.last(), face.getStepX(), face.getStepY(), face.getStepZ());
            }
        }
    }

    private static void drawGlows(Minecraft mc, RenderLevelStageEvent event, float partial) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Set<BlockPos> drawn = new HashSet<>();
        for (Altar altar : ALTARS.values()) {
            for (Glow glow : altar.glows) {
                BlockPos pos = glow.pos();
                if (!drawn.add(pos)) continue;
                pose.pushPose();
                pose.translate(pos.getX() + 0.5 - camera.x, pos.getY() + 0.5 - camera.y, pos.getZ() + 0.5 - camera.z);
                pose.scale(GLOW_SCALE, GLOW_SCALE, GLOW_SCALE);
                pose.translate(-0.5F, -0.5F, -0.5F);
                if (glow.fluid()) {
                    drawFluid(mc, pose, buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS)), pos);
                }
                if (!glow.quads().isEmpty()) {
                    BlockState state = mc.level.getBlockState(pos);
                    VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
                    for (BakedQuad quad : glow.quads()) {
                        int tint = quad.isTinted() ? mc.getBlockColors().getColor(state, mc.level, pos, quad.getTintIndex()) : -1;
                        consumer.putBulkData(pose.last(), quad,
                                (tint >> 16 & 255) / 255.0F, (tint >> 8 & 255) / 255.0F, (tint & 255) / 255.0F, 1.0F,
                                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                } else if (mc.level.getBlockEntity(pos) instanceof CofferBlockEntity coffer
                        && mc.getBlockEntityRenderDispatcher().getRenderer(coffer) instanceof CofferRenderer cofferRenderer) {
                    cofferRenderer.renderGlow(coffer, partial, pose, buffers);
                }
                pose.popPose();
            }
        }
        buffers.endBatch();
    }

    private static void rumble(Level level, BlockPos pos, long now) {
        RandomSource random = level.random;
        if (Math.floorMod(now, 30L) == 0L) {
            play(level, pos, SoundEvents.WARDEN_HEARTBEAT, 1.0F, 0.6F);
        }
        if (Math.floorMod(now, 60L) == 0L) {
            play(level, pos, SoundEvents.BEACON_AMBIENT, 1.2F, 0.5F);
        }
        if (random.nextInt(14) == 0) {
            play(level, pos, SoundEvents.DEEPSLATE_BREAK, 0.8F, 0.5F + random.nextFloat() * 0.2F);
        }
        if (random.nextInt(45) == 0) {
            play(level, pos, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.5F + random.nextFloat() * 0.15F);
        }
        if (random.nextInt(120) == 0) {
            play(level, pos, SoundEvents.GLASS_BREAK, 0.5F, 0.5F);
        }
    }

    private static void play(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, volume, pitch, false);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (ALTARS.isEmpty() || mc.level == null || mc.isPaused() || RubinateRealmRenderer.isActive()) return;
        Vec3 camera = event.getCamera().getPosition();
        double strength = 0.0;
        for (Map.Entry<BlockPos, Altar> entry : ALTARS.entrySet()) {
            if (!entry.getValue().tearing) continue;
            double distance = Math.sqrt(entry.getKey().distToCenterSqr(camera.x, camera.y, camera.z));
            strength = Math.max(strength, 1.0 - distance / SHAKE_RANGE);
        }
        if (strength <= 0.0) return;
        double time = mc.level.getGameTime() + event.getPartialTick();
        float amount = (float) (SHAKE_DEGREES * strength * mc.options.screenEffectScale().get());
        event.setPitch(event.getPitch() + amount * (float) Math.sin(time * 2.3));
        event.setYaw(event.getYaw() + amount * (float) Math.sin(time * 3.1 + 1.7));
        event.setRoll(event.getRoll() + amount * (float) Math.sin(time * 1.9 + 4.2));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shader == null
                || ALTARS.isEmpty() || RubinateRealmRenderer.isActive()) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (depth == null || depth.width != main.width || depth.height != main.height) {
            if (depth != null) {
                depth.destroyBuffers();
            }
            depth = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        }
        depth.copyDepthFrom(main);
        main.bindWrite(false);
        Matrix4f inverse = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert();
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        for (Map.Entry<BlockPos, Altar> entry : ALTARS.entrySet()) {
            BlockPos pos = entry.getKey();
            Altar altar = entry.getValue();
            shader.setSampler("DepthSampler", depth.getDepthTextureId());
            shader.safeGetUniform("InverseViewProjection").set(inverse);
            shader.safeGetUniform("Center").set(
                    (float) (pos.getX() + 0.5 - camera.x),
                    (float) (pos.getY() + 0.5 - camera.y),
                    (float) (pos.getZ() + 0.5 - camera.z));
            shader.safeGetUniform("Radius").set(RADIUS);
            shader.safeGetUniform("Strength").set(altar.previous + (altar.current - altar.previous) * partial);
            RenderSystem.setShader(() -> shader);
            BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            builder.addVertex(-1.0F, -1.0F, 0.0F);
            builder.addVertex(1.0F, -1.0F, 0.0F);
            builder.addVertex(1.0F, 1.0F, 0.0F);
            builder.addVertex(-1.0F, 1.0F, 0.0F);
            BufferUploader.drawWithShader(builder.buildOrThrow());
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        drawGlows(Minecraft.getInstance(), event, partial);
    }
}
