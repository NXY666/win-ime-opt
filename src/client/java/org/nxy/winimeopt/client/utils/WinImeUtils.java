package org.nxy.winimeopt.client.utils;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.win32.StdCallLibrary;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.nxy.winimeopt.client.jna.COMPOSITIONFORM;
import org.nxy.winimeopt.client.jna.LOGFONTW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings("SpellCheckingInspection")
public final class WinImeUtils {
	private static final Logger log = LoggerFactory.getLogger(WinImeUtils.class);

	/**
	 * 保存原始 IME Context（窗口级，必须和 HWND 配对）
	 */
	private static WinNT.HANDLE savedHimc = null;

	private WinImeUtils() {}

	/**
	 * 彻底禁用 IME（解绑 + 关闭）
	 */
	public static void disableIme(Minecraft client) {
		WinDef.HWND hwnd = getClientWindowHandle(client);

		if (!hasImeContext(client)) {
			log.warn("IME 已经是禁用状态，无需禁用");
			return;
		}

		if (savedHimc != null) {
			log.warn("HIMC 已缓存，可能有问题");
		}

		savedHimc = Imm32.INSTANCE.ImmAssociateContext(hwnd, null);
	}

	/**
	 * 恢复 / 启用 IME
	 */
	public static void enableIme(Minecraft client) {
		WinDef.HWND hwnd = getClientWindowHandle(client);

		if (hasImeContext(client)) {
			log.warn("IME 已经是开启状态，无需启用");
			if (savedHimc != null) {
				log.warn("但 HIMC 缓存未清理，可能有问题");
			}
			return;
		}

		if (savedHimc == null) {
			log.warn("HIMC 缓存丢失{}", savedHimc);
			var tmp = Imm32.INSTANCE.ImmGetContext(hwnd);
			log.warn("尝试重新获取 HIMC：{}", tmp);
			Imm32.INSTANCE.ImmReleaseContext(hwnd, tmp);
			return;
		}

		savedHimc = Imm32.INSTANCE.ImmAssociateContext(hwnd, savedHimc);

		// ② 打开 IME
		// Imm32.INSTANCE.ImmSetOpenStatus(himc, true);
	}

	/**
	 * 获取当前 IME 开启状态
	 */
	public static boolean getImeOpenStatus(Minecraft client) {
		WinDef.HWND hwnd = getClientWindowHandle(client);

		var himc = Imm32.INSTANCE.ImmGetContext(hwnd);
		if (himc == null) {
			return false;
		}

		try {
			return Imm32.INSTANCE.ImmGetOpenStatus(himc);
		} finally {
			Imm32.INSTANCE.ImmReleaseContext(hwnd, himc);
		}
	}

	public static boolean hasImeContext(Minecraft client) {
		WinDef.HWND hwnd = getClientWindowHandle(client);

		var himc = Imm32.INSTANCE.ImmGetContext(hwnd);
		if (himc == null) {
			return false;
		}

		Imm32.INSTANCE.ImmReleaseContext(hwnd, himc);
		return true;
	}

	private static WinDef.HWND getClientWindowHandle(Minecraft client) {
		var glfwWindow = client.getWindow().handle();
		var hwndValue = GLFWNativeWin32.glfwGetWin32Window(glfwWindow);
		return new WinDef.HWND(Pointer.createConstant(hwndValue));
	}

	/**
	 * 更新输入法候选/组合窗口的位置（屏幕坐标）
	 */
	public static void updateImePosition(Minecraft client, int screenX, int screenY) {
		WinDef.HWND hwnd = getClientWindowHandle(client);
		WinNT.HANDLE hIMC = Imm32.INSTANCE.ImmGetContext(hwnd);
		if (hIMC == null) {
			return;
		}

		COMPOSITIONFORM form = new COMPOSITIONFORM();
		form.dwStyle = 0x0020; // CFS_POINT
		form.ptCurrentPos.x = screenX;
		form.ptCurrentPos.y = screenY;

		Imm32.INSTANCE.ImmSetCompositionWindow(hIMC, form);
		Imm32.INSTANCE.ImmReleaseContext(hwnd, hIMC);
	}

	/**
	 * 设置预编辑（composition / inline）字体（影响你截图里 shu'ru 那一行）
	 *
	 * @param client      Minecraft 客户端实例
	 * @param pixelHeight 字号（像素高度）。建议传正数，这里会自动取负值（Windows 约定：负值表示字符高度）
	 * @param faceName    字体名（例如 "Microsoft YaHei UI" / "微软雅黑"）。传 null 或空字符串则仅改大小。
	 */
	public static void updateImeCompositionFont(Minecraft client, int pixelHeight, String faceName) {
		WinDef.HWND hwnd = getClientWindowHandle(client);
		WinNT.HANDLE hIMC = Imm32.INSTANCE.ImmGetContext(hwnd);
		if (hIMC == null) {
			return;
		}

		LOGFONTW lf = new LOGFONTW();
		lf.lfHeight = -Math.abs(pixelHeight);

		if (faceName != null && !faceName.isEmpty()) {
			char[] chars = faceName.toCharArray();
			int n = Math.min(chars.length, lf.lfFaceName.length - 1);
			System.arraycopy(chars, 0, lf.lfFaceName, 0, n);
			lf.lfFaceName[n] = 0; // NUL 结尾
		}

		Imm32.INSTANCE.ImmSetCompositionFontW(hIMC, lf);
		Imm32.INSTANCE.ImmReleaseContext(hwnd, hIMC);
	}

	/* imm32 */
	@SuppressWarnings({"UnusedReturnValue"})
	private interface Imm32 extends StdCallLibrary {
		Imm32 INSTANCE = Native.load("imm32", Imm32.class);

		WinNT.HANDLE ImmGetContext(WinDef.HWND hWnd);

		WinNT.HANDLE ImmAssociateContext(WinDef.HWND hWnd, WinNT.HANDLE hIMC);

		boolean ImmSetOpenStatus(WinNT.HANDLE hIMC, boolean open);

		boolean ImmGetOpenStatus(WinNT.HANDLE hIMC);

		boolean ImmReleaseContext(WinDef.HWND hWnd, WinNT.HANDLE hIMC);

		boolean ImmSetCompositionWindow(WinNT.HANDLE hIMC, COMPOSITIONFORM form);

		boolean ImmSetCompositionFontW(WinNT.HANDLE hIMC, LOGFONTW lplf);
	}
}
