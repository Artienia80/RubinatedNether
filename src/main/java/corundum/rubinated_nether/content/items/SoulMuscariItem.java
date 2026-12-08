package corundum.rubinated_nether.content.items;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SignApplicator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * Soul Muscari as an item: a placeable flower that also behaves like a Glow Ink Sac on signs.
 * Crafting uses go through the {@code rubinated_nether:glow_ink_sacs} item tag.
 */
public class SoulMuscariItem extends BlockItem implements SignApplicator {
	public SoulMuscariItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public boolean tryApplyToSign(Level level, SignBlockEntity sign, boolean isFront, Player player) {
		boolean alreadyGlowing = (isFront ? sign.getFrontText() : sign.getBackText()).hasGlowingText();
		if (!alreadyGlowing && sign.updateText(text -> text.setHasGlowingText(true), isFront)) {
			level.playSound(null, sign.getBlockPos(), SoundEvents.GLOW_INK_SAC_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
			return true;
		}
		return false;
	}
}
