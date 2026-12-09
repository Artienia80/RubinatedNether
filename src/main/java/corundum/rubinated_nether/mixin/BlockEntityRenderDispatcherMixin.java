package corundum.rubinated_nether.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import corundum.rubinated_nether.client.render.RealmImmunity;
import corundum.rubinated_nether.client.render.RealmLight;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockEntityRenderDispatcher.class, priority = 900)
public class BlockEntityRenderDispatcherMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void rubinated_nether$hideInRealm(E blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, CallbackInfo ci) {
        if (RubinateRealmRenderer.isWorldBlockEntityHidden(blockEntity) && !RealmImmunity.isBlockImmune(blockEntity.getBlockState())) {
            ci.cancel();
        }
    }

    @ModifyArg(method = "setupAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"), index = 4, require = 0)
    private static int rubinated_nether$realmLight(int packedLight) {
        return RealmLight.apply(packedLight);
    }
}
