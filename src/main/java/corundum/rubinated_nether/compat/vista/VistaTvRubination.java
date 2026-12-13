package corundum.rubinated_nether.compat.vista;

import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.common.cassette.CassetteItem;
import net.mehvahdjukaar.vista.common.cassette.CassetteTape;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VistaTvRubination {
	private static final double SEARCH_RADIUS = 10.0;
	private VistaTvRubination() {
	}

	public static List<BlockPos> replaceCassettes(Level level, BlockPos altarPos) {
		List<BlockPos> replaced = new ArrayList<>();
		if (!(level instanceof ServerLevel)) return replaced;

		Optional<? extends Holder<CassetteTape>> runes = level.registryAccess()
				.registryOrThrow(VistaMod.CASSETTE_TAPE_REGISTRY_KEY)
				.getHolder(VistaRunicCassette.RUNES);
		if (runes.isEmpty()) return replaced;

		int radius = (int) Math.ceil(SEARCH_RADIUS);
		for (BlockPos checkPos : BlockPos.betweenClosed(
				altarPos.offset(-radius, -radius, -radius),
				altarPos.offset(radius, radius, radius))) {
			if (altarPos.distSqr(checkPos) > SEARCH_RADIUS * SEARCH_RADIUS) continue;
			if (!(level.getBlockEntity(checkPos) instanceof TVBlockEntity tv)) continue;
			if (!tv.isPowered()) continue;

			ItemStack current = tv.getDisplayedItem();
			if (!(current.getItem() instanceof CassetteItem)) continue;

			Holder<CassetteTape> tape = current.get(VistaMod.CASSETTE_TAPE_COMPONENT.get());
			if (tape != null && tape.is(VistaRunicCassette.RUNES)) continue;

			ItemStack replacement = new ItemStack(VistaMod.CASSETTE.get());
			replacement.set(VistaMod.CASSETTE_TAPE_COMPONENT.get(), runes.get());
			tv.setItem(0, replacement);
			tv.setChanged();
			replaced.add(checkPos.immutable());
		}
		return replaced;
	}
}
