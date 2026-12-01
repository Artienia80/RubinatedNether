package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import corundum.rubinated_nether.utils.RNConfig;
import net.irisshaders.iris.api.v0.IrisApi;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.function.BooleanSupplier;

@OnlyIn(Dist.CLIENT)
public class ShaderHelper {
	private static final BooleanSupplier shaderPackInUse;
	private static final boolean IRIS_LOADED = ModList.get().isLoaded("iris");
	private static MethodHandle irisPipeline;
	private static MethodHandle irisSetMainBound;
	private static MethodHandle irisBindDefault;
	private static boolean irisFailed;
	private static boolean packTargetBound;

	static {
		if (ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus")) {
			shaderPackInUse = () -> IrisApi.getInstance().isShaderPackInUse();
		} else if (ClassLoader.getPlatformClassLoader().getDefinedPackage("net.optifine") != null) {
			shaderPackInUse = optifineShadersInUse();
		} else {
			shaderPackInUse = () -> false;
		}
	}

	public static boolean isShaderPackInUse() {
		return shaderPackInUse.getAsBoolean();
	}

	public static boolean isRenderingShadowPass() {
		if (!IRIS_LOADED) return false;
		try {
			return IrisApi.getInstance().isRenderingShadowPass();
		} catch (Throwable ignored) {
			return false;
		}
	}

	public static boolean canDrawRealm() {
		if (!isShaderPackInUse()) return true;
		return RNConfig.shaderPackRealm && IRIS_LOADED && !irisFailed;
	}

	public static boolean bindPackTarget(RenderTarget main) {
		if (!IRIS_LOADED || irisFailed || !isShaderPackInUse() || !RNConfig.shaderPackRealm) return false;
		try {
			if (irisPipeline == null) {
				MethodHandles.Lookup lookup = MethodHandles.publicLookup();
				Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
				Class<?> manager = Class.forName("net.irisshaders.iris.pipeline.PipelineManager");
				Class<?> pipeline = Class.forName("net.irisshaders.iris.pipeline.IrisRenderingPipeline");
				MethodHandle getManager = lookup.findStatic(iris, "getPipelineManager", MethodType.methodType(manager));
				MethodHandle getPipeline = lookup.findVirtual(manager, "getPipelineNullable", MethodType.methodType(Class.forName("net.irisshaders.iris.pipeline.WorldRenderingPipeline")));
				irisSetMainBound = lookup.findVirtual(pipeline, "setIsMainBound", MethodType.methodType(void.class, boolean.class));
				irisBindDefault = lookup.findVirtual(pipeline, "bindDefault", MethodType.methodType(void.class));
				irisPipeline = MethodHandles.filterReturnValue(getManager, getPipeline);
			}
			Object pipeline = irisPipeline.invoke();
			if (pipeline == null || !irisBindDefault.type().parameterType(0).isInstance(pipeline)) return false;
			irisSetMainBound.invoke(pipeline, false);
			irisBindDefault.invoke(pipeline);
			com.mojang.blaze3d.systems.RenderSystem.viewport(0, 0, main.viewWidth, main.viewHeight);
			packTargetBound = true;
			return true;
		} catch (Throwable t) {
			irisFailed = true;
			packTargetBound = false;
			org.slf4j.LoggerFactory.getLogger("RN/ShaderHelper").error("Iris pipeline bind failed", t);
			return false;
		}
	}

	public static void releasePackTarget(RenderTarget main) {
		if (!packTargetBound) return;
		packTargetBound = false;
		main.bindWrite(false);
	}

	/**
	 * Code taken from Flywheel by Jozufozu, licensed under MIT.
	 * Thank you for your scary reflection magic.
	 */
	private static BooleanSupplier optifineShadersInUse() {
		try {
			Class<?> ofShaders = Class.forName("net.optifine.shaders.Shaders");
			Field field = ofShaders.getDeclaredField("shaderPackLoaded");
			field.setAccessible(true);
			return () -> {
				try {
					return field.getBoolean(null);
				} catch (IllegalAccessException ignored) {
					return false;
				}
			};
		} catch (Exception ignored) {
			return () -> false;
		}
	}
}
