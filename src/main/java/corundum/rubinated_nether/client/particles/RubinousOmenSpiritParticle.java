package corundum.rubinated_nether.client.particles;

import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class RubinousOmenSpiritParticle {
    private static final int MIN_INTERVAL = 20;
    private static final int INTERVAL_SPREAD = 21;

    private RubinousOmenSpiritParticle() {
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private long nextAt;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            if (!RNConfig.rubinousOmenParticles) {
                return null;
            }
            long now = level.getGameTime();
            if (now < this.nextAt && this.nextAt - now <= MIN_INTERVAL + INTERVAL_SPREAD) {
                return null;
            }
            this.nextAt = now + MIN_INTERVAL + level.random.nextInt(INTERVAL_SPREAD);
            return new RubySpiritParticle(level, x, y, z, this.sprites);
        }
    }
}
