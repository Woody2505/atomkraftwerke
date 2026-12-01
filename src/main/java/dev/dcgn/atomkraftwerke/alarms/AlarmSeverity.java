package dev.dcgn.atomkraftwerke.alarms;

/** Schweregrade in aufsteigender Reihenfolge (siehe docs/project.md, Abschnitt 10.1). */
public enum AlarmSeverity {
	NORMAL("Normal"),
	INFO("Info"),
	WARNING("Warnung"),
	CRITICAL("Kritisch"),
	SHUTDOWN("Abschaltung");

	private final String germanName;

	AlarmSeverity(String germanName) {
		this.germanName = germanName;
	}

	public String germanName() {
		return germanName;
	}

	public AlarmSeverity max(AlarmSeverity other) {
		return other.ordinal() > ordinal() ? other : this;
	}
}
