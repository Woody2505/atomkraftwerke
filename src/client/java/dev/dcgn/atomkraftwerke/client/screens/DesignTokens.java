package dev.dcgn.atomkraftwerke.client.screens;

import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;

/** Farbpalette des Designsystems als ARGB (siehe docs/project.md, Abschnitt 8.2). */
public final class DesignTokens {
	public static final int BACKGROUND = 0xFF1B1F23;
	public static final int PANEL = 0xFF2A2F35;
	public static final int PANEL_BORDER = 0xFF3A4047;
	public static final int ACCENT = 0xFF4A90C2;
	public static final int TEXT_PRIMARY = 0xFFFFFFFF;
	public static final int TEXT_SECONDARY = 0xFFB8BEC6;
	public static final int STATUS_NORMAL = 0xFF4CAF50;
	public static final int STATUS_WARNING = 0xFFF0A030;
	public static final int STATUS_CRITICAL = 0xFFE04040;
	public static final int STATUS_INFO = 0xFF4A90C2;
	/** Zusätzliche gedämpfte Töne für Diagramme. */
	public static final int TRACK = 0xFF22272C;
	public static final int HEAT = 0xFFD9774A;
	public static final int INACTIVE = 0xFF5A6068;

	private DesignTokens() {
	}

	public static int severityColor(AlarmSeverity severity) {
		return switch (severity) {
			case NORMAL -> STATUS_NORMAL;
			case INFO -> STATUS_INFO;
			case WARNING -> STATUS_WARNING;
			case CRITICAL, SHUTDOWN -> STATUS_CRITICAL;
		};
	}
}
