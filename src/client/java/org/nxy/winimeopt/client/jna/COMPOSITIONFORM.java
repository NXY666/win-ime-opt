package org.nxy.winimeopt.client.jna;

import com.sun.jna.Structure;
import com.sun.jna.platform.win32.WinDef;

import java.util.List;

@SuppressWarnings("unused")
@Structure.FieldOrder({"dwStyle", "ptCurrentPos", "rcArea"})
public class COMPOSITIONFORM extends Structure {
	public int dwStyle;

	public WinDef.POINT ptCurrentPos = new WinDef.POINT();

	public WinDef.RECT rcArea = new WinDef.RECT();

	@Override
	protected List<String> getFieldOrder() {
		return List.of("dwStyle", "ptCurrentPos", "rcArea");
	}
}