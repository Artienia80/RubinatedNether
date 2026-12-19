package corundum.rubinated_nether.client.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class FootprintParticle extends TextureSheetParticle {
    private static final int LIFETIME = 70;
    private static final int FADE_TICKS = 45;
    private static final float HALF_SIZE = 0.1F;
    private static final float NEAR_MIN = 0.5F;
    private static final float NEAR_MAX = 1.4F;
    private static final double FOOT_OFFSET = 0.11;
    private static final int FULL_BRIGHT = 15728880;

    private final float sin;
    private final float cos;

    protected FootprintParticle(ClientLevel level, double x, double y, double z, double yaw, double side, SpriteSet sprites) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        double radians = Math.toRadians(yaw);
        this.sin = (float) Math.sin(radians);
        this.cos = (float) Math.cos(radians);
        this.x += this.cos * FOOT_OFFSET * side;
        this.z += this.sin * FOOT_OFFSET * side;
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.setPos(this.x, this.y, this.z);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.hasPhysics = false;
        this.lifetime = LIFETIME;
        this.rCol = 1.0F;
        this.gCol = 0.0F;
        this.bCol = 0.0F;
        this.alpha = 1.0F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        int fadeStart = this.lifetime - FADE_TICKS;
        if (this.age > fadeStart) {
            this.alpha = Mth.clamp(1.0F - (this.age - fadeStart) / (float) FADE_TICKS, 0.0F, 1.0F);
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (this.x - cam.x());
        float cy = (float) (this.y - cam.y());
        float cz = (float) (this.z - cam.z());
        float near = Mth.clamp((Mth.sqrt(cx * cx + cy * cy + cz * cz) - NEAR_MIN) / (NEAR_MAX - NEAR_MIN), 0.0F, 1.0F);
        float shown = this.alpha * near;
        if (shown <= 0.0F) {
            return;
        }
        float rightX = this.cos;
        float rightZ = this.sin;
        float forwardX = -this.sin;
        float forwardZ = this.cos;
        float[] px = new float[4];
        float[] pz = new float[4];
        float[] widthSigns = {-1.0F, 1.0F, 1.0F, -1.0F};
        float[] lengthSigns = {1.0F, 1.0F, -1.0F, -1.0F};
        for (int i = 0; i < 4; i++) {
            px[i] = cx + rightX * HALF_SIZE * widthSigns[i] + forwardX * HALF_SIZE * lengthSigns[i];
            pz[i] = cz + rightZ * HALF_SIZE * widthSigns[i] + forwardZ * HALF_SIZE * lengthSigns[i];
        }
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        float[] us = {u0, u1, u1, u0};
        float[] vs = {v0, v0, v1, v1};
        int light = this.getLightColor(partialTicks);
        for (int i = 0; i < 4; i++) {
            buffer.addVertex(px[i], cy, pz[i]).setUv(us[i], vs[i]).setColor(this.rCol, this.gCol, this.bCol, shown).setLight(light);
        }
        for (int i = 3; i >= 0; i--) {
            buffer.addVertex(px[i], cy, pz[i]).setUv(us[i], vs[i]).setColor(this.rCol, this.gCol, this.bCol, shown).setLight(light);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double yaw, double side, double unused) {
            return new FootprintParticle(level, x, y, z, yaw, side, this.sprites);
        }
    }
}
