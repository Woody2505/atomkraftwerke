package dev.dcgn.atomkraftwerke.simulation;

import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.alarms.AlarmState;

import java.util.List;

/**
 * Unveränderliche Momentaufnahme des Anlagenzustands für Netzwerk und Anzeige.
 *
 * @param values Messwerte in der Reihenfolge von {@link Measurement}
 * @param flags  Bitmaske, siehe Konstanten
 */
public record PlantSnapshot(
		int plantId,
		long sequence,
		double simulationTime,
		float timeScale,
		OperatingMode mode,
		AlarmSeverity overallSeverity,
		int flags,
		float[] values,
		List<AlarmEntry> alarms
) {
	public static final int FLAG_SCRAM = 1;
	public static final int FLAG_TURBINE_ONLINE = 1 << 1;
	public static final int FLAG_COOLING_PUMP_RUNNING = 1 << 2;
	public static final int FLAG_RPV_FORMED = 1 << 3;
	/** Bit für Pumpe i läuft: {@code FLAG_PUMP_RUNNING_0 << i}. */
	public static final int FLAG_PUMP_RUNNING_0 = 1 << 8;

	/** Eintrag der Alarmliste. */
	public record AlarmEntry(AlarmId id, AlarmState state, double raisedAt) {
	}

	public float get(Measurement m) {
		return values[m.ordinal()];
	}

	public boolean flag(int flag) {
		return (flags & flag) != 0;
	}

	public boolean pumpRunning(int index) {
		return flag(FLAG_PUMP_RUNNING_0 << index);
	}
}
