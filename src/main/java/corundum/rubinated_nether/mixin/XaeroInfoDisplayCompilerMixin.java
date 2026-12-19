package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmCoordScramble;
import corundum.rubinated_nether.client.render.RealmMiniMap;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "xaero.hud.minimap.info.render.compile.InfoDisplayCompiler", remap = false)
public class XaeroInfoDisplayCompilerMixin {

	@ModifyVariable(method = "addLine(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
	private Component rubinated_nether$obfuscateCoordinates(Component line) {
		if (line != null && RealmMiniMap.active() && line.getString().matches("-?\\d+(, -?\\d+){0,2}")) {
			return RealmCoordScramble.scramble(line.getString());
		}
		return line;
	}
}
