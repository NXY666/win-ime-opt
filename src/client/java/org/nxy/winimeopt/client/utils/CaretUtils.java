package org.nxy.winimeopt.client.utils;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import org.nxy.winimeopt.mixin.client.accessors.EditBoxAccessor;
import org.nxy.winimeopt.mixin.client.accessors.MultiLineEditBoxAccessor;
import org.nxy.winimeopt.mixin.client.accessors.MultilineStringViewAccessor;

public final class CaretUtils {
	private CaretUtils() {}

	public record CaretRect(int x, int y, int w, int h) {}

	public static CaretRect getEditBoxCaret(EditBox box) {
		EditBoxAccessor a = (EditBoxAccessor) box;

		int cursor = box.getCursorPosition();
		String value = box.getValue();

		int displayPos = a.getDisplayPos();
		Font font = a.getFont();

		// 可见文本（和原版 renderWidget 一致）
		String visible = font.plainSubstrByWidth(
			value.substring(displayPos),
			box.getInnerWidth()
		);

		int l = cursor - displayPos;

		int caretX;
		if (l >= 0 && l <= visible.length()) {
			caretX = a.getTextX() + font.width(visible.substring(0, l));
		} else {
			caretX = a.getTextX();
		}

		// 转成“相对于元素”
		int localX = caretX - box.getX();
		int localY = (a.getTextY() - 1) - box.getY();

		return new CaretRect(localX, localY, 1, 11);
	}

	public static CaretRect getMultiLineCaret(MultiLineEditBox box) {
		MultiLineEditBoxAccessor a = (MultiLineEditBoxAccessor) box;
		MultilineTextField tf = a.getTextField();
		Font font = a.getFont();

		String value = tf.value();
		int cursor = tf.cursor();

		// 原版固定 padding = 4
		int innerLeft = 4;
		int innerTop = 4;

		int y = innerTop;

		for (Object obj : tf.iterateLines()) {
			MultilineStringViewAccessor line = (MultilineStringViewAccessor) obj;
			if (cursor >= line.beginIndex() && cursor <= line.endIndex()) {
				int localX = innerLeft + font.width(value.substring(line.beginIndex(), cursor));
				int localY = (int) (y - box.scrollAmount()) - 1;

				return new CaretRect(localX, localY, 1, 11);
			}
			y += 9; // 行高，源码常量
		}

		return new CaretRect(innerLeft, innerTop - 1, 1, 11);
	}
}