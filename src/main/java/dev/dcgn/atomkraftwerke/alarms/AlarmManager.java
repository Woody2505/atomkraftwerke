package dev.dcgn.atomkraftwerke.alarms;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Wertet den Alarmkatalog aus und verwaltet Lebenszyklus, Quittierung und Historie
 * (siehe docs/project.md, Abschnitte 10.2 bis 10.6).
 */
public final class AlarmManager {
	public static final int HISTORY_SIZE = 100;

	/** Instanzen, die noch angezeigt werden (aktiv oder behoben, aber unquittiert). */
	private final Map<AlarmId, AlarmInstance> current = new EnumMap<>(AlarmId.class);
	/** Seit wann die Auslösebedingung ununterbrochen erfüllt ist (für die Ansprechverzögerung). */
	private final Map<AlarmId, Double> pendingSince = new EnumMap<>(AlarmId.class);
	private final Deque<AlarmInstance> history = new ArrayDeque<>();
	/** Ereignisse seit dem letzten Abruf, für die sofortige Übertragung an Clients. */
	private final List<AlarmInstance> events = new ArrayList<>();

	public void evaluate(PlantState s, DerivedValues d) {
		double t = s.simulationTime;
		for (AlarmId id : AlarmId.values()) {
			AlarmInstance inst = current.get(id);
			boolean active = inst != null && inst.state.isActive();
			if (!active) {
				if (id.trigger(s, d)) {
					Double since = pendingSince.get(id);
					if (since == null) {
						since = t;
						pendingSince.put(id, t);
					}
					if (t - since >= id.delaySeconds()) {
						pendingSince.remove(id);
						raise(id, t);
					}
				} else {
					pendingSince.remove(id);
				}
			} else if (id.clear(s, d)) {
				clear(inst, t);
				if (id == AlarmId.COOLANT_FLOW_WARNING) {
					s.coolingRestoredUntil = t + 30.0;
				}
			}
		}
	}

	private void raise(AlarmId id, double t) {
		AlarmInstance old = current.remove(id);
		if (old != null) {
			moveToHistory(old);
		}
		AlarmInstance inst = new AlarmInstance(id, t);
		current.put(id, inst);
		events.add(inst.copy());
	}

	private void clear(AlarmInstance inst, double t) {
		inst.clearedAt = t;
		if (inst.state == AlarmState.ACTIVE_ACKNOWLEDGED) {
			inst.state = AlarmState.CLEARED;
			current.remove(inst.id);
			moveToHistory(inst);
		} else {
			inst.state = AlarmState.CLEARED_UNACKNOWLEDGED;
		}
		events.add(inst.copy());
	}

	public boolean acknowledge(AlarmId id) {
		AlarmInstance inst = current.get(id);
		if (inst == null) {
			return false;
		}
		if (inst.state == AlarmState.ACTIVE_UNACKNOWLEDGED) {
			inst.state = AlarmState.ACTIVE_ACKNOWLEDGED;
		} else if (inst.state == AlarmState.CLEARED_UNACKNOWLEDGED) {
			inst.state = AlarmState.CLEARED;
			current.remove(id);
			moveToHistory(inst);
		} else {
			return false;
		}
		events.add(inst.copy());
		return true;
	}

	public void acknowledgeAll() {
		for (AlarmId id : new ArrayList<>(current.keySet())) {
			acknowledge(id);
		}
	}

	private void moveToHistory(AlarmInstance inst) {
		history.addFirst(inst);
		while (history.size() > HISTORY_SIZE) {
			history.removeLast();
		}
	}

	public boolean isActive(AlarmId id) {
		AlarmInstance inst = current.get(id);
		return inst != null && inst.state.isActive();
	}

	/** Höchster Schweregrad aller aktiven Alarme. */
	public AlarmSeverity overallSeverity() {
		AlarmSeverity max = AlarmSeverity.NORMAL;
		for (AlarmInstance inst : current.values()) {
			if (inst.state.isActive()) {
				max = max.max(inst.id.severity());
			}
		}
		return max;
	}

	/** Angezeigte Instanzen, sortiert nach Schweregrad (absteigend) und Zeit (neueste zuerst). */
	public List<AlarmInstance> currentAlarms() {
		List<AlarmInstance> list = new ArrayList<>();
		for (AlarmInstance inst : current.values()) {
			list.add(inst.copy());
		}
		list.sort((a, b) -> {
			int c = Boolean.compare(b.state.isActive(), a.state.isActive());
			if (c != 0) {
				return c;
			}
			c = Integer.compare(b.id.severity().ordinal(), a.id.severity().ordinal());
			return c != 0 ? c : Double.compare(b.raisedAt, a.raisedAt);
		});
		return list;
	}

	public List<AlarmInstance> history() {
		return Collections.unmodifiableList(new ArrayList<>(history));
	}

	public List<AlarmInstance> drainEvents() {
		List<AlarmInstance> out = new ArrayList<>(events);
		events.clear();
		return out;
	}

	public void reset() {
		current.clear();
		pendingSince.clear();
		events.clear();
	}

	public void write(DataOutputStream out) throws IOException {
		out.writeInt(current.size());
		for (AlarmInstance inst : current.values()) {
			writeInstance(out, inst);
		}
		out.writeInt(history.size());
		for (AlarmInstance inst : history) {
			writeInstance(out, inst);
		}
	}

	public void read(DataInputStream in) throws IOException {
		reset();
		history.clear();
		int n = in.readInt();
		for (int i = 0; i < n && i < 64; i++) {
			AlarmInstance inst = readInstance(in);
			if (inst != null) {
				current.put(inst.id, inst);
			}
		}
		int h = in.readInt();
		for (int i = 0; i < h && i < HISTORY_SIZE; i++) {
			AlarmInstance inst = readInstance(in);
			if (inst != null) {
				history.addLast(inst);
			}
		}
	}

	private static void writeInstance(DataOutputStream out, AlarmInstance inst) throws IOException {
		out.writeUTF(inst.id.name());
		out.writeDouble(inst.raisedAt);
		out.writeDouble(inst.clearedAt);
		out.writeInt(inst.state.ordinal());
	}

	private static AlarmInstance readInstance(DataInputStream in) throws IOException {
		String name = in.readUTF();
		double raised = in.readDouble();
		double cleared = in.readDouble();
		int state = in.readInt();
		AlarmId id;
		try {
			id = AlarmId.valueOf(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
		AlarmState[] states = AlarmState.values();
		return new AlarmInstance(id, raised, cleared, states[Math.max(0, Math.min(states.length - 1, state))]);
	}
}
