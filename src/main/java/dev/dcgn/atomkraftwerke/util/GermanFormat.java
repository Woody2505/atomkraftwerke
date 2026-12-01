package dev.dcgn.atomkraftwerke.util;

/**
 * Zahlenformat nach docs/project.md, Abschnitt 7.7: Dezimalkomma und schmaler Tausendertrenner.
 * Ohne Objekte aus {@link java.text} und ohne Locale-Abhängigkeit.
 */
public final class GermanFormat {
	/** Tausendertrenner. Ein normales Leerzeichen, weil die Minecraft-Schrift schmale Leerzeichen nicht sicher enthält. */
	public static final char THOUSANDS = ' ';

	private GermanFormat() {
	}

	public static String number(double value, int decimals) {
		if (!Double.isFinite(value)) {
			return "–";
		}
		StringBuilder sb = new StringBuilder(16);
		double factor = Math.pow(10, decimals);
		long scaled = Math.round(Math.abs(value) * factor);
		if (value < 0 && scaled != 0) {
			sb.append('−');
		}
		long intPart = scaled / (long) factor;
		long frac = scaled % (long) factor;
		String digits = Long.toString(intPart);
		int len = digits.length();
		for (int i = 0; i < len; i++) {
			sb.append(digits.charAt(i));
			int rest = len - i - 1;
			if (rest > 0 && rest % 3 == 0) {
				sb.append(THOUSANDS);
			}
		}
		if (decimals > 0) {
			sb.append(',');
			String f = Long.toString(frac);
			for (int i = f.length(); i < decimals; i++) {
				sb.append('0');
			}
			sb.append(f);
		}
		return sb.toString();
	}

	/** Simulationszeit als h:mm:ss. */
	public static String duration(double seconds) {
		long s = Math.max(0, (long) Math.floor(seconds));
		long h = s / 3600;
		long m = (s % 3600) / 60;
		long sec = s % 60;
		return h + ":" + (m < 10 ? "0" : "") + m + ":" + (sec < 10 ? "0" : "") + sec;
	}
}
