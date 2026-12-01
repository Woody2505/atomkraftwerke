package dev.dcgn.atomkraftwerke.client.screens;

import net.minecraft.util.FormattedCharSequence;

/**
 * Fertig aufbereiteter Bildschirminhalt in virtuellen Pixeln. Wird nur bei neuen Daten neu erzeugt
 * und dann in jedem Bild unverändert gezeichnet (siehe docs/project.md, Abschnitt 13.3).
 */
public final class ScreenFrame {
	/** Je Rechteck: x, y, Breite, Höhe, Ebene. */
	public final float[] rects;
	public final int[] rectColors;
	public final int rectCount;
	/** Je Text: x, y, Skalierung. */
	public final float[] textPos;
	public final int[] textColors;
	public final FormattedCharSequence[] texts;
	public final int textCount;
	/** Abbildung der Zeichenfläche auf die Monitorwand in virtuellen Pixeln. */
	public final float offsetX;
	public final float offsetY;
	public final float scale;
	/** Schlüssel, aus dem der Inhalt entstand. */
	public final long dataVersion;
	public final int width;
	public final int height;
	public final int screenType;
	public final boolean blinkPhase;

	ScreenFrame(float[] rects, int[] rectColors, int rectCount, float[] textPos, int[] textColors, FormattedCharSequence[] texts,
			int textCount, float offsetX, float offsetY, float scale, long dataVersion, int width, int height, int screenType,
			boolean blinkPhase) {
		this.rects = rects;
		this.rectColors = rectColors;
		this.rectCount = rectCount;
		this.textPos = textPos;
		this.textColors = textColors;
		this.texts = texts;
		this.textCount = textCount;
		this.offsetX = offsetX;
		this.offsetY = offsetY;
		this.scale = scale;
		this.dataVersion = dataVersion;
		this.width = width;
		this.height = height;
		this.screenType = screenType;
		this.blinkPhase = blinkPhase;
	}

	public boolean matches(long dataVersion, int width, int height, int screenType, boolean blinkPhase) {
		return this.dataVersion == dataVersion && this.width == width && this.height == height
				&& this.screenType == screenType && this.blinkPhase == blinkPhase;
	}
}
