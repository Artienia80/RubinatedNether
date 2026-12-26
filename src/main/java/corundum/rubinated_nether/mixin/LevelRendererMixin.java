package corundum.rubinated_nether.mixin;

import com.mojang.blaze3d.vertex.VertexBuffer;
import corundum.rubinated_nether.client.render.RealmSkip;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LevelRenderer.class, priority = 1500)
public class LevelRendererMixin {

    @Inject(method = "renderLevel", at = @At(value = "CONSTANT", args = "stringValue=translucent", shift = At.Shift.AFTER))
    private void rubinated_nether$snapshotBeforeTranslucent(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera, GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        RubinateRealmRenderer.snapshotBeforeTranslucent();
    }

    @Redirect(method = "renderSectionLayer", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;draw()V"), require = 0)
    private void rubinated_nether$skipTerrain(VertexBuffer buffer) {
        if (!RealmSkip.world() || !RubinateRealmRenderer.coversSky()) {
            buffer.draw();
        }
    }
}
