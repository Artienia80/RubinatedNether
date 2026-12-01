package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Wraps a vanilla dimension's effects so the sky, clouds and weather are skipped while a realm covers the screen.
 * Everything else is forwarded untouched. This replaces what would otherwise need mixins on LevelRenderer: NeoForge
 * lets dimension effects veto those three passes.
 */
public class RealmSkyEffects extends DimensionSpecialEffects {
    private final DimensionSpecialEffects delegate;

    public RealmSkyEffects(DimensionSpecialEffects delegate) {
        super(delegate.getCloudHeight(), delegate.hasGround(), delegate.skyType(), delegate.forceBrightLightmap(), delegate.constantAmbientLight());
        this.delegate = delegate;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return this.delegate.getBrightnessDependentFogColor(fogColor, brightness);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return this.delegate.isFoggyAt(x, z);
    }

    @Nullable
    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return this.delegate.getSunriseColor(timeOfDay, partialTicks);
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera, Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        if (RubinateRealmRenderer.coversSky()) return true;
        return this.delegate.renderSky(level, ticks, partialTick, modelViewMatrix, camera, projectionMatrix, isFoggy, setupFog);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX, double camY, double camZ, Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        if (RubinateRealmRenderer.hidesLateLayers()) return true;
        return this.delegate.renderClouds(level, ticks, partialTick, poseStack, camX, camY, camZ, modelViewMatrix, projectionMatrix);
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture, double camX, double camY, double camZ) {
        if (RubinateRealmRenderer.hidesLateLayers()) return true;
        return this.delegate.renderSnowAndRain(level, ticks, partialTick, lightTexture, camX, camY, camZ);
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return this.delegate.tickRain(level, ticks, camera);
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, Vector3f colors) {
        this.delegate.adjustLightmapColors(level, partialTicks, skyDarken, blockLightRedFlicker, skyLight, pixelX, pixelY, colors);
    }
}
