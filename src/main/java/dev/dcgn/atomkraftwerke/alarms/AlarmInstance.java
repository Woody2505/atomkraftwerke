package dev.dcgn.atomkraftwerke.alarms;

/** Laufzeitinstanz eines Alarms. */
public final class AlarmInstance {
	public final AlarmId id;
	public final double raisedAt;
	public double clearedAt = -1;
	public AlarmState state = AlarmState.ACTIVE_UNACKNOWLEDGED;

	public AlarmInstance(AlarmId id, double raisedAt) {
		this.id = id;
		this.raisedAt = raisedAt;
	}

	public AlarmInstance(AlarmId id, double raisedAt, double clearedAt, AlarmState state) {
		this.id = id;
		this.raisedAt = raisedAt;
		this.clearedAt = clearedAt;
		this.state = state;
	}

	public AlarmInstance copy() {
		return new AlarmInstance(id, raisedAt, clearedAt, state);
	}
}
