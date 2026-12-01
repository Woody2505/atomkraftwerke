package dev.dcgn.atomkraftwerke.simulation;

/** Betriebszustände der Anlage (siehe docs/project.md, Abschnitt 6.6). */
public enum OperatingMode {
	SHUTDOWN("Abgeschaltet"),
	STARTUP("Anfahren"),
	POWER_OPERATION("Leistungsbetrieb"),
	ABNORMAL("Störung"),
	SCRAM("Notabschaltung"),
	DECAY_HEAT_REMOVAL("Nachkühlung");

	private final String germanName;

	OperatingMode(String germanName) {
		this.germanName = germanName;
	}

	public String germanName() {
		return germanName;
	}
}
