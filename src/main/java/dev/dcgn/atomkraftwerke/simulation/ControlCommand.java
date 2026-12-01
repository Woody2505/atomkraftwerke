package dev.dcgn.atomkraftwerke.simulation;

/**
 * Ein Befehl an die Simulation. Wird in eine Warteschlange gestellt und im nächsten Schritt angewendet.
 *
 * @param type  Art des Befehls
 * @param index Pumpennummer, Alarm-Ordinalzahl oder Szenario-Ordinalzahl (sonst 0)
 * @param value Sollwert, falls benötigt (sonst 0)
 */
public record ControlCommand(CommandType type, int index, double value) {
	public static ControlCommand of(CommandType type) {
		return new ControlCommand(type, 0, 0);
	}

	public static ControlCommand of(CommandType type, int index) {
		return new ControlCommand(type, index, 0);
	}

	public static ControlCommand value(CommandType type, double value) {
		return new ControlCommand(type, 0, value);
	}

	public static ControlCommand scenario(Scenario scenario) {
		return new ControlCommand(CommandType.SCENARIO, scenario.ordinal(), 0);
	}
}
