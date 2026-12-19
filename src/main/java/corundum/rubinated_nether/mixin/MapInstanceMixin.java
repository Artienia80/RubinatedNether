package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmUiState;
import com.google.common.collect.Iterables;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.MapRenderer$MapInstance")
public class MapInstanceMixin {
    @WrapOperation(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;getDecorations()Ljava/lang/Iterable;"
            )
    )
    private Iterable<MapDecoration> rubinated_nether$hidePlayerMarkers(MapItemSavedData data, Operation<Iterable<MapDecoration>> original) {
        Iterable<MapDecoration> decorations = original.call(data);
        if (!RealmUiState.active()) {
            return decorations;
        }
        return Iterables.filter(decorations, decoration -> decoration.type().unwrapKey()
                .map(key -> !key.location().getPath().startsWith("player"))
                .orElse(true));
    }
}
