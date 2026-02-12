package org.nxy.winimeopt.client.jna;

import com.sun.jna.Structure;

@SuppressWarnings("unused")
@Structure.FieldOrder({
	"lfHeight", "lfWidth", "lfEscapement", "lfOrientation", "lfWeight",
	"lfItalic", "lfUnderline", "lfStrikeOut", "lfCharSet", "lfOutPrecision",
	"lfClipPrecision", "lfQuality", "lfPitchAndFamily", "lfFaceName"
})
public class LOGFONTW extends Structure {
	public int lfHeight;

	public int lfWidth;

	public int lfEscapement;

	public int lfOrientation;

	public int lfWeight;

	public byte lfItalic;

	public byte lfUnderline;

	public byte lfStrikeOut;

	public byte lfCharSet;

	public byte lfOutPrecision;

	public byte lfClipPrecision;

	public byte lfQuality;

	public byte lfPitchAndFamily;

	// LF_FACESIZE = 32
	public char[] lfFaceName = new char[32];

	public void setFaceName(String name) {
		char[] src = name.toCharArray();
		int n = Math.min(src.length, lfFaceName.length - 1);
		System.arraycopy(src, 0, lfFaceName, 0, n);
		lfFaceName[n] = 0;
	}
}