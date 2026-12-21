package corundum.rubinated_nether.client.particles;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;

public class RippleParticle extends Particle {
    private static final int FRAME_TICKS = 3;
    private static final float HALF_SIZE = 0.45F;
    private static final float INSET = 0.0004F;
    private static final int FULL_BRIGHT = 15728880;

    private static final ParticleRenderType RENDER_TYPE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
            if (!RippleTextures.ensure()) {
                return null;
            }
            RenderSystem.depthMask(true);
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, RippleTextures.ATLAS);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }
    };

    private final int variant;

    protected RippleParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.hasPhysics = false;
        this.lifetime = RippleTextures.FRAMES * FRAME_TICKS;
        this.variant = this.random.nextInt(RippleTextures.VARIANTS);
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (this.x - cam.x());
        float cy = (float) (this.y - cam.y());
        float cz = (float) (this.z - cam.z());
        int frame = Math.min(RippleTextures.FRAMES - 1, (int) ((this.age + partialTicks) / FRAME_TICKS));
        float u0 = this.variant / (float) RippleTextures.VARIANTS + INSET;
        float u1 = (this.variant + 1) / (float) RippleTextures.VARIANTS - INSET;
        float v0 = frame / (float) RippleTextures.FRAMES + INSET;
        float v1 = (frame + 1) / (float) RippleTextures.FRAMES - INSET;
        float[] px = {cx - HALF_SIZE, cx + HALF_SIZE, cx + HALF_SIZE, cx - HALF_SIZE};
        float[] pz = {cz - HALF_SIZE, cz - HALF_SIZE, cz + HALF_SIZE, cz + HALF_SIZE};
        float[] us = {u0, u1, u1, u0};
        float[] vs = {v0, v0, v1, v1};
        for (int i = 0; i < 4; i++) {
            buffer.addVertex(px[i], cy, pz[i]).setUv(us[i], vs[i]).setColor(1.0F, 1.0F, 1.0F, 1.0F).setLight(FULL_BRIGHT);
        }
        for (int i = 3; i >= 0; i--) {
            buffer.addVertex(px[i], cy, pz[i]).setUv(us[i], vs[i]).setColor(1.0F, 1.0F, 1.0F, 1.0F).setLight(FULL_BRIGHT);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return RENDER_TYPE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xd, double yd, double zd) {
            return new RippleParticle(level, x, y, z);
        }
    }
}
