package dev.dcgn.atomkraftwerke.alarms;

/** Lebenszyklus einer Alarminstanz (siehe docs/project.md, Abschnitt 10.3). */
public enum AlarmState {
	ACTIVE_UNACKNOWLEDGED,
	ACTIVE_ACKNOWLEDGED,
	CLEARED_UNACKNOWLEDGED,
	CLEARED;

	public boolean isActive() {
		return this == ACTIVE_UNACKNOWLEDGED || this == ACTIVE_ACKNOWLEDGED;
	}

	public boolean isAcknowledged() {
		return this == ACTIVE_ACKNOWLEDGED || this == CLEARED;
	}
}
