package corundum.rubinated_nether.utils;

import java.lang.reflect.Method;

public final class RNProcessBars {
	public static final int BAR_HEIGHT = 26;
	public static final int BOX_EXTRA = 32;
	public static final int LINE_HEIGHT = 9;
	public static final int TEXT_PADDING = 37;

	private static Method hover;
	private static boolean unavailable;

	public static int offset(boolean flipped, int descriptionLines) {
		return flipped ? BOX_EXTRA + descriptionLines * LINE_HEIGHT : BAR_HEIGHT;
	}

	public static void invokeHover(Object widget, Object... args) {
		if (unavailable) return;
		try {
			if (hover == null) {
				for (Method method : widget.getClass().getDeclaredMethods()) {
					if (method.getName().equals("drawHover") && method.getParameterCount() == args.length) {
						method.setAccessible(true);
						hover = method;
						break;
					}
				}
				if (hover == null) {
					unavailable = true;
					return;
				}
			}
			hover.invoke(widget, args);
		} catch (ReflectiveOperationException | RuntimeException e) {
			unavailable = true;
		}
	}

	private RNProcessBars() {}
}
