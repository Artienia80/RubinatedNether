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


@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmScrambleCompat {
    private record Entry(String item, String property, float min, float max) {
        Entry(String item, String property) {
            this(item, property, 0.0F, 1.0F);
        }

        Entry(String item, String property, float max) {
            this(item, property, 0.0F, max);
        }
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry("caverns_and_chasms:depth_gauge", "caverns_and_chasms:depth"),
            new Entry("caverns_and_chasms:barometer", "caverns_and_chasms:weather"),
            new Entry("spelunkery:depth_gauge", "spelunkery:depth"),
            new Entry("spelunkery:magnetic_compass", "spelunkery:angle"),
            new Entry("urkazmoontools:moonclock_item", "urkazmoontools:moonphase", 0.8F),
            new Entry("spectrum:crescent_clock", "minecraft:phase", 1.125F),
            new Entry("netherexp:sanctum_compass", "minecraft:angle"),
            new Entry("ore_compass:basic_ore_compass", "ore_compass:angle"),
            new Entry("ore_compass:advanced_ore_compass", "ore_compass:angle"),
            new Entry("ore_compass:master_ore_compass", "ore_compass:angle"),
            new Entry("cold_sweat:thermometer", "cold_sweat:temperature", -1.0F, 1.01F),
            new Entry("explorerscompass:explorerscompass", "explorerscompass:angle"),
            new Entry("naturescompass:naturescompass", "naturescompass:angle")

            );

    private static final Set<String> SCRAMBLED_TEXT_KEYS = Set.of(
            "tooltip.spelunkery.depth_gauge_depth",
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
                        .ifPresent(item -> scramble(item, ResourceLocation.parse(entry.property()), entry.min(), entry.max()));
            }
        });
    }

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
        scramble(item, property, 0.0F, 1.0F);
    }

    public static void scramble(Item item, ResourceLocation property, float min, float max) {
        ItemPropertyFunction original = ItemProperties.getProperty(new ItemStack(item), property);
        if (original == null) {
            return;
        }
        ItemProperties.register(item, property, (stack, level, entity, seed) -> RealmUiState.active()
                ? min + (max - min) * (((Util.getMillis() + seed * 97L) % 3000L) / 3000.0F)
                : original.call(stack, level, entity, seed));
    }
}
