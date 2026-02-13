package org.nxy.winimeopt.client;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.MappingResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.CharacterEvent;
import org.nxy.winimeopt.client.utils.CaretUtils;
import org.nxy.winimeopt.client.utils.WinImeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IME 管理器 - 负责 IME 状态管理和业务逻辑
 */
public final class ImeManager {
	private static final Map<Class<?>, Boolean> CHAR_TYPED_CACHE = new ConcurrentHashMap<>();

	private static final Logger imeLog = LoggerFactory.getLogger(ImeManager.class);

	/**
	 * 强制模式标志：true 表示用户手动强制设置了 IME 状态
	 */
	private static boolean forceMode = false;

	private ImeManager() {}

	/**
	 * 每 tick 更新 IME 状态
	 */
	public static void tick(Minecraft client) {
		boolean hasScreen = client.screen != null;

		boolean shouldEnable = false;

		if (hasScreen) {
			var focused = client.screen.getFocused();
			client.screen.children();
			shouldEnable = focused != null && shouldEnableIme(focused);
		}

		boolean isEnabled = WinImeUtils.hasImeContext(client);

		// 如果当前无 screen，强制关闭
		if (!hasScreen && forceMode) {
			imeLog.info("当前无 Screen，IME 强制模式已禁用");
			forceMode = false;
		}

		// 如果状态已经一致，则取消强制模式
		if (shouldEnable == isEnabled && forceMode) {
			imeLog.info("启用状态不再冲突，IME 强制模式已禁用");
			forceMode = false;
		}

		// 状态变更
		if (!forceMode && shouldEnable != isEnabled) {
			imeLog.info("IME 状态变更：{} -> {}",
			            isEnabled ? "已启用" : "已禁用",
			            shouldEnable ? "已启用" : "已禁用");

			if (shouldEnable) {
				enableIme(client);
			} else {
				disableIme(client);
			}

			isEnabled = shouldEnable; // 同步状态
		}

		// 仅在启用时更新
		if (isEnabled) {
			updateImeDetail(client);
		}
	}

	/**
	 * 切换 IME 状态（启用 <-> 禁用）
	 */
	public static void toggleImeState(Minecraft client) {
		// 切换到相反状态
		boolean newState = !WinImeUtils.getImeOpenStatus(client);

		// 切换强制模式
		forceMode = !forceMode;

		// 执行切换
		if (newState) {
			enableIme(client);
			imeLog.info("强制启用 IME");
		} else {
			disableIme(client);
			imeLog.info("强制禁用 IME");
		}
	}

	private static void enableIme(Minecraft client) {
		WinImeUtils.enableIme(client);
	}

	private static void disableIme(Minecraft client) {
		WinImeUtils.disableIme(client);
	}

	/**
	 * 递归获取最内层的 focused 组件
	 */
	private static GuiEventListener getDeepestFocused(GuiEventListener listener) {
		if (listener instanceof ContainerEventHandler ceh) {
			var focused = ceh.getFocused();
			if (focused != null) {
				// 递归获取更深层的组件
				return getDeepestFocused(focused);
			}
		}
		// 已经是最内层组件，或者容器没有子组件
		return listener;
	}

	private static boolean shouldEnableIme(Object obj) {
		// 如果是 ContainerEventHandler，尝试获取其 focused 子组件
		if (obj instanceof ContainerEventHandler ceh) {
			var focused = ceh.getFocused();
			if (focused != null) {
				// 递归检查子组件
				return shouldEnableIme(focused);
			}
		}

		// 对于非容器或没有子组件的情况，使用缓存
		return CHAR_TYPED_CACHE.computeIfAbsent(obj.getClass(), cls -> {
			String charTypedName = getCharTypedRuntimeName();
			if (charTypedName == null) {
				imeLog.warn("无法获取 charTyped 方法的运行时名称，无法识别是否支持 IME");
				return true;
			}

			try {
				Method m = cls.getMethod(charTypedName, CharacterEvent.class);
				return !m.getDeclaringClass().isInterface();
			} catch (NoSuchMethodException e) {
				imeLog.warn("类 {} 没有 charTyped 方法，无法识别是否支持 IME", cls.getName());
				return true;
			}
		});
	}

	private static String getCharTypedRuntimeName() {
		try {
			MappingResolver mr = FabricLoader.getInstance().getMappingResolver();

			String owner = "net.minecraft.class_364";
			String name = "method_25400";
			String desc = "(Lnet/minecraft/class_11905;)Z";

			return mr.mapMethodName("intermediary", owner, name, desc);
		} catch (Throwable t) {
			imeLog.warn("获取 charTyped 方法的运行时名称失败，可能导致 IME 识别失效", t);
		}

		try {
			Method m = Arrays.stream(GuiEventListener.class.getMethods())
				.filter(x -> x.getReturnType() == boolean.class
					&& x.getParameterCount() == 1
					&& x.getParameterTypes()[0] == CharacterEvent.class)
				.findFirst().orElseThrow();

			return m.getName();
		} catch (Throwable t) {
			imeLog.warn("无法通过识别方法签名找到 charTyped 方法", t);
		}

		return null;
	}

	private static void updateImeDetail(Minecraft client) {
		if (client.screen == null) {
			return;
		}

		int x = 0, y = 0;

		var focused = client.screen.getFocused();

		if (focused != null) {
			// 递归获取最内层的组件
			var deepestFocused = getDeepestFocused(focused);

			ScreenRectangle rect = deepestFocused.getRectangle();
			x = rect.left();
			y = rect.top();

			if (deepestFocused instanceof EditBox box) {
				try {
					var caret = CaretUtils.getEditBoxCaret(box);
					x += caret.x();
					y += caret.y();
				} catch (Throwable t) {
					imeLog.warn("获取 EditBox 光标位置失败", t);
				}
			} else if (deepestFocused instanceof MultiLineEditBox box) {
				try {
					var caret = CaretUtils.getMultiLineCaret(box);
					x += caret.x();
					y += caret.y();
				} catch (Throwable t) {
					imeLog.warn("获取 MultiLineEditBox 光标位置失败", t);
				}
			}
		}

		int scale = client.getWindow().getGuiScale();
		var lineHeight = client.font.lineHeight;

		try {
			WinImeUtils.updateImePosition(client, x * scale, y * scale);
		} catch (Throwable t) {
			imeLog.warn("更新 IME 候选位置失败", t);
		}

		try {
			WinImeUtils.updateImeCompositionFont(client, lineHeight * scale, null);
		} catch (Throwable t) {
			imeLog.warn("更新 IME 候选字体失败", t);
		}
	}
}
