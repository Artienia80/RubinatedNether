package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public record GrayscaleSpriteSource(ResourceLocation resource, ResourceLocation sprite, boolean core) implements SpriteSource {
	public static final MapCodec<GrayscaleSpriteSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ResourceLocation.CODEC.fieldOf("resource").forGetter(GrayscaleSpriteSource::resource),
			ResourceLocation.CODEC.fieldOf("sprite").forGetter(GrayscaleSpriteSource::sprite),
			Codec.BOOL.optionalFieldOf("core", false).forGetter(GrayscaleSpriteSource::core)
	).apply(instance, GrayscaleSpriteSource::new));

	private static final float CORE_START = 0.65F;
	private static final float CORE_END = 0.95F;

	private static SpriteSourceType type;

	@SubscribeEvent
	public static void onRegisterSpriteSources(RegisterSpriteSourceTypesEvent event) {
		type = new SpriteSourceType(CODEC);
		event.register(ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "grayscale"), type);
	}

	@Override
	public void run(ResourceManager manager, Output output) {
		ResourceLocation file = TEXTURE_ID_CONVERTER.idToFile(resource);
		Optional<Resource> found = manager.getResource(file);
		if (found.isEmpty()) {
			RubinatedNether.LOGGER.warn("Missing texture for grayscale sprite: {}", file);
			return;
		}
		output.add(sprite, loader -> load(file, found.get()));
	}

	private SpriteContents load(ResourceLocation file, Resource source) {
		try (InputStream stream = source.open()) {
			ResourceMetadata metadata = source.metadata();
			NativeImage image = NativeImage.read(stream);
			FrameSize size = metadata.getSection(AnimationMetadataSection.SERIALIZER)
					.orElse(AnimationMetadataSection.EMPTY)
					.calculateFrameSize(image.getWidth(), image.getHeight());
			grayscale(image);
			return new SpriteContents(sprite, size, image, metadata);
		} catch (IOException exception) {
			RubinatedNether.LOGGER.error("Failed to load grayscale sprite from {}", file, exception);
			return null;
		}
	}

	private void grayscale(NativeImage image) {
		int brightest = 1;
		for (int x = 0; x < image.getWidth(); x++) {
			for (int y = 0; y < image.getHeight(); y++) {
				int pixel = image.getPixelRGBA(x, y);
				if (FastColor.ABGR32.alpha(pixel) > 0) {
					brightest = Math.max(brightest, luminance(pixel));
				}
			}
		}
		for (int x = 0; x < image.getWidth(); x++) {
			for (int y = 0; y < image.getHeight(); y++) {
				int pixel = image.getPixelRGBA(x, y);
				int value = Math.min(255, luminance(pixel) * 255 / brightest);
				int alpha = FastColor.ABGR32.alpha(pixel);
				if (core) {
					alpha = Math.round(alpha * whiteness(value / 255.0F));
					value = 255;
				}
				image.setPixelRGBA(x, y, FastColor.ABGR32.color(alpha, value, value, value));
			}
		}
	}

	private static float whiteness(float value) {
		float progress = Mth.clamp((value - CORE_START) / (CORE_END - CORE_START), 0.0F, 1.0F);
		return progress * progress * (3.0F - 2.0F * progress);
	}

	private static int luminance(int pixel) {
		return (FastColor.ABGR32.red(pixel) * 299 + FastColor.ABGR32.green(pixel) * 587 + FastColor.ABGR32.blue(pixel) * 114) / 1000;
	}

	@Override
	public SpriteSourceType type() {
		return type;
	}
}
