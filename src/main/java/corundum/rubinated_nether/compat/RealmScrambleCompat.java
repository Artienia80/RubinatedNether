package corundum.rubinated_nether.compat;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.render.RealmUiState;
import corundum.rubinated_nether.utils.RubinatedText;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Makes dial-style items from other mods spin randomly while the player is inside the Rubinate realm,
 * the same way vanilla compasses and clocks do (see RNClientSubscriber#scrambleInRealm).
 *
 * Runs on load complete so the other mod has already registered its own item properties; the item
 * and the property are looked up by id, so a mod that is not installed (or renamed something) is skipped.
 *
 * To support another mod, add a block of entries below: one mod per patch.
 */
@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmScrambleCompat {
    private record Entry(String item, String property) {
    }

    private static final List<Entry> ENTRIES = List.of(
            // Caverns & Chasms
            new Entry("caverns_and_chasms:depth_gauge", "caverns_and_chasms:depth"),
            new Entry("caverns_and_chasms:barometer", "caverns_and_chasms:weather"),
            // Spelunkery
            new Entry("spelunkery:depth_gauge", "spelunkery:depth"),
            new Entry("spelunkery:magnetic_compass", "spelunkery:angle")
    );

    /**
     * Translation keys whose numbers leak the player's position (tooltips, action bar). Their arguments are
     * replaced by random Rubin base-32 glyphs that change every 70 ms, like the F3 screen.
     */
    private static final Set<String> SCRAMBLED_TEXT_KEYS = Set.of(
            // Spelunkery: "Current Elevation: Y = %s" (depth gauge tooltip and action bar)
            "tooltip.spelunkery.depth_gauge_depth",
            // Supplementaries: "Y: %d" (altimeter action bar)
            "message.supplementaries.altimeter"
    );

    private static final long CHANGE_EVERY_MS = 70L;
    private static final long SECRET = ThreadLocalRandom.current().nextLong();

    private RealmScrambleCompat() {
    }

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> {
            for (Entry entry : ENTRIES) {
                ResourceLocation itemId = ResourceLocation.parse(entry.item());
                BuiltInRegistries.ITEM.getOptional(itemId)
                        .ifPresent(item -> scramble(item, ResourceLocation.parse(entry.property())));
            }
        });
    }

    /** 0..1 sweep that loops every 3 seconds, the same motion the scrambled dial items use. */
    public static double spin(long salt) {
        return ((net.minecraft.Util.getMillis() + salt * 97L) % 3000L) / 3000.0;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!RealmUiState.active()) {
            return;
        }
        List<Component> lines = event.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            lines.set(i, scrambleText(lines.get(i)));
        }
    }

    /** Returns the component with its numbers scrambled if it is one of the listed keys, otherwise unchanged. */
    public static Component scrambleText(Component component) {
        if (component.getContents() instanceof TranslatableContents contents
                && SCRAMBLED_TEXT_KEYS.contains(contents.getKey())) {
            Object[] args = new Object[Math.max(1, contents.getArgs().length)];
            for (int i = 0; i < args.length; i++) {
                args[i] = scrambledNumber(i);
            }
            return Component.translatable(contents.getKey(), args).setStyle(component.getStyle());
        }
        return component;
    }

    private static Component scrambledNumber(int index) {
        long bucket = net.minecraft.Util.getMillis() / CHANGE_EVERY_MS;
        Random random = new Random(SECRET ^ (bucket * 0x9E3779B97F4A7C15L) ^ ((index + 1L) * 0xC2B2AE3D27D4EB4FL));
        StringBuilder digits = new StringBuilder();
        int count = 2 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            RubinatedText.appendBase32Frame(digits, random.nextInt(32));
        }
        return Component.literal(digits.toString()).withStyle(Style.EMPTY.withFont(RubinatedText.RUBIN_FONT));
    }

    /** Replaces one item property so it spins randomly in the realm and is untouched everywhere else. */
    public static void scramble(Item item, ResourceLocation property) {
        ItemPropertyFunction original = ItemProperties.getProperty(new ItemStack(item), property);
        if (original == null) {
            return;
        }
        ItemProperties.register(item, property, (stack, level, entity, seed) -> RealmUiState.active()
                ? ((Util.getMillis() + seed * 97L) % 3000L) / 3000.0F
                : original.call(stack, level, entity, seed));
    }
}
