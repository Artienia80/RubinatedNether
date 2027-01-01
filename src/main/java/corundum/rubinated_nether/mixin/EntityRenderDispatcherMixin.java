package corundum.rubinated_nether.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import corundum.rubinated_nether.client.render.RealmImmunity;
import corundum.rubinated_nether.client.render.RealmLight;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import corundum.rubinated_nether.client.render.ScoricottaFireOverlay;
import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.utils.BrazierTracker;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityRenderDispatcher.class, priority = 900)
public class EntityRenderDispatcherMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$hideInRealm(Entity entity, double x, double y, double z, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (RubinateRealmRenderer.isActive() && !RealmImmunity.isEntityImmune(entity)) {
            ci.cancel();
        }
    }

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$skipHiddenEntities(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (RNConfig.realmSkipWorldDrawing && RubinateRealmRenderer.isActive() && !RealmImmunity.isEntityImmune(entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void rubinated_nether$realmShaderLight(Entity entity, float partialTick, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(RealmLight.applyEntity(entity, cir.getReturnValueI()));
    }

    @Inject(method = "renderFlame", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$onRenderFlame(PoseStack poseStack, MultiBufferSource buffer, Entity entity, Quaternionf quaternion, CallbackInfo ci) {
        if (RubinateRealmRenderer.isActive()) {
            ci.cancel();
            return;
        }

        if (rubinated_nether$brazierHidesFlame(entity)) {
            ci.cancel();
            return;
        }

        DyeColor color = ScoricottaFireOverlay.colorOf(entity);
        if (color != null) {
            ScoricottaFireOverlay.renderEntityFlame(poseStack, buffer, entity, quaternion, color);
            ci.cancel();
        }
    }

    @Unique
    private static boolean rubinated_nether$brazierHidesFlame(Entity entity) {
        if (!RNConfig.brazierPowerDisableFireOverlay) {
            return false;
        }

        if (entity instanceof LivingEntity livingEntity && livingEntity.hasEffect(RNEffects.BRAZIER_POWER)) {
            return true;
        }

        if (entity instanceof Player player
                && BrazierTracker.anyInRange(player.level(), player.getX(), player.getY(), player.getZ(), RNConfig.brazierEffectRange)) {
            return true;
        }

        return RNConfig.brazierPowerLavaImmuneItems
                && entity instanceof ItemEntity itemEntity
                && BrazierTracker.anyInRange(itemEntity.level(), itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), RNConfig.brazierEffectRange);
    }
}
