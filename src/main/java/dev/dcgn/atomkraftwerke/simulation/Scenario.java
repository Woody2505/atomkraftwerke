package dev.dcgn.atomkraftwerke.simulation;

import java.util.Locale;

/** Demonstrationsszenarien (siehe docs/project.md, Abschnitt 6.9). */
public enum Scenario {
	/** Setzt die Anlage auf stationären Nennbetrieb zurück. */
	NORMAL("normalbetrieb"),
	/** Alle Hauptkühlmittelpumpen auf 85 % Drehzahl. */
	REDUCED_FLOW("reduzierter_fluss"),
	/** Hauptkühlmittelpumpe 1 fällt aus. */
	PUMP_TRIP("pumpenausfall"),
	/** Pumpen 1 und 2 fallen aus: die Kerntemperatur steigt bis in den kritischen Bereich. */
	TEMPERATURE_RISE("temperaturanstieg"),
	/** Steuerstäbe werden um 10 % weiter eingefahren. */
	ROD_INSERTION("staebe_einfahren"),
	/** Manuelle Notabschaltung. */
	SCRAM("notabschaltung"),
	/** Alle Pumpen werden wieder gestartet. */
	RESTORE_COOLING("kuehlung_wiederherstellen"),
	/** Ausfall der Kühlwasserpumpe (Kondensator). */
	CONDENSER_COOLING_LOSS("kuehlwasserausfall");

	private final String commandName;

	Scenario(String commandName) {
		this.commandName = commandName;
	}

	public String commandName() {
		return commandName;
	}

	public static Scenario byCommandName(String name) {
		String n = name.toLowerCase(Locale.ROOT);
		for (Scenario s : values()) {
			if (s.commandName.equals(n) || s.name().equalsIgnoreCase(n)) {
				return s;
			}
		}
		return null;
	}
}
