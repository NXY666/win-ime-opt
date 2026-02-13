package org.nxy.winimeopt.mixin.client;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.nxy.winimeopt.client.ImeManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Final
	@Shadow
	private Minecraft minecraft;

	@Unique
	private static final Logger imeLog = LoggerFactory.getLogger(KeyboardHandlerMixin.class);

	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void imeopt$ctrlSpaceToggleIme(long windowHandle, int action, KeyEvent keyEvent, CallbackInfo ci) {
		// 只处理当前窗口
		if (windowHandle != this.minecraft.getWindow().handle()) return;

		if (this.minecraft.screen == null) {
			return;
		}

		// GLFW_PRESS = 1
		if (action == GLFW.GLFW_PRESS
			&& keyEvent.key() == GLFW.GLFW_KEY_SPACE
			&& keyEvent.hasControlDown()
		) {
			try {
				// 强制切换 IME 状态
				ImeManager.toggleImeState(this.minecraft);
				imeLog.info("通过 Ctrl+Space 强制切换 IME 状态");
			} catch (Throwable t) {
				imeLog.warn("切换 IME 状态失败", t);
			}

			// 取消后续处理：避免 Ctrl+Space 继续传给 Screen / KeyMapping
			ci.cancel();
		}
	}
}
