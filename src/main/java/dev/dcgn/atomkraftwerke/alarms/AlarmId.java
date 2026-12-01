package dev.dcgn.atomkraftwerke.alarms;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.OperatingMode;
import dev.dcgn.atomkraftwerke.simulation.PlantState;

/**
 * Alarmkatalog (siehe docs/project.md, Abschnitt 10.4). Jeder Eintrag hat eine Auslöse- und eine
 * Rücksetzbedingung (Hysterese) sowie eine Ansprechverzögerung in Sekunden Simulationszeit.
 * Die Schwellen sind illustrativ.
 */
public enum AlarmId {
	COOLANT_FLOW_WARNING(AlarmSeverity.WARNING, PlantSystem.PRIMARY_LOOP, 2.0,
			"Kühlmittelfluss niedrig", "Primärkühlmittelfluss unterhalb des normalen Betriebsbereichs.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return d.primaryFlow < 0.9;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return d.primaryFlow > 0.93;
		}
	},
	COOLANT_PUMP_TRIP(AlarmSeverity.WARNING, PlantSystem.PRIMARY_LOOP, 0.0,
			"Hauptkühlmittelpumpe ausgefallen", "Hauptkühlmittelpumpe ausgefallen. Pumpe läuft aus.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			for (boolean running : s.pumpRunning) {
				if (!running) {
					return true;
				}
			}
			return false;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return !trigger(s, d);
		}
	},
	STEAM_GENERATOR_WARNING(AlarmSeverity.WARNING, PlantSystem.SECONDARY_LOOP, 5.0,
			"Dampferzeuger", "Wärmeübertragung im Dampferzeuger nimmt ab.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return d.thermalPowerMw > 300 && d.steamGeneratorMw < 0.8 * d.thermalPowerMw;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return d.thermalPowerMw <= 300 || d.steamGeneratorMw > 0.85 * d.thermalPowerMw;
		}
	},
	PRIMARY_PRESSURE_HIGH(AlarmSeverity.WARNING, PlantSystem.PRIMARY_LOOP, 1.0,
			"Primärdruck hoch", "Primärdruck oberhalb des normalen Betriebsbereichs.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return d.primaryPressureBar > 165;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return d.primaryPressureBar < 163;
		}
	},
	CONDENSER_COOLING_WARNING(AlarmSeverity.WARNING, PlantSystem.COOLING, 2.0,
			"Kondensatorkühlung", "Kühlung des Kondensators unzureichend.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return d.coolingFlow < 0.8;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return d.coolingFlow > 0.85;
		}
	},
	REACTOR_TEMPERATURE_WARNING(AlarmSeverity.WARNING, PlantSystem.REACTOR, 1.0,
			"Reaktortemperatur hoch", "Reaktortemperatur oberhalb des normalen Betriebsbereichs.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return s.coreTemperature > 625;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return s.coreTemperature < 618;
		}
	},
	REACTOR_TEMPERATURE_CRITICAL(AlarmSeverity.CRITICAL, PlantSystem.REACTOR, 1.0,
			"Reaktortemperatur kritisch", "Reaktortemperatur überschreitet den festgelegten Simulationsgrenzwert.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return s.coreTemperature > 650;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return s.coreTemperature < 643;
		}
	},
	EMERGENCY_SHUTDOWN(AlarmSeverity.SHUTDOWN, PlantSystem.SAFETY, 0.0,
			"Notabschaltung", "Notabschaltung aktiviert. Steuerstäbe fallen ein.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return s.scramActive;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return !s.scramActive;
		}
	},
	TURBINE_TRIP(AlarmSeverity.INFO, PlantSystem.TURBINE_GENERATOR, 0.0,
			"Turbine abgeschaltet", "Turbine abgeschaltet. Keine elektrische Leistung.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return !s.turbineOnline;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return s.turbineOnline;
		}
	},
	DECAY_HEAT_REMOVAL_ACTIVE(AlarmSeverity.INFO, PlantSystem.REACTOR, 0.0,
			"Nachkühlung aktiv", "Nachkühlung aktiv. Nachzerfallswärme wird abgeführt.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return s.mode == OperatingMode.DECAY_HEAT_REMOVAL;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return !trigger(s, d);
		}
	},
	COOLING_RESTORED(AlarmSeverity.INFO, PlantSystem.PRIMARY_LOOP, 0.0,
			"Kühlung wiederhergestellt", "Kühlmittelfluss wiederhergestellt.") {
		@Override
		boolean trigger(PlantState s, DerivedValues d) {
			return s.simulationTime < s.coolingRestoredUntil;
		}

		@Override
		boolean clear(PlantState s, DerivedValues d) {
			return !trigger(s, d);
		}
	};

	private final AlarmSeverity severity;
	private final PlantSystem system;
	private final double delaySeconds;
	private final String title;
	private final String description;

	AlarmId(AlarmSeverity severity, PlantSystem system, double delaySeconds, String title, String description) {
		this.severity = severity;
		this.system = system;
		this.delaySeconds = delaySeconds;
		this.title = title;
		this.description = description;
	}

	abstract boolean trigger(PlantState s, DerivedValues d);

	abstract boolean clear(PlantState s, DerivedValues d);

	public AlarmSeverity severity() {
		return severity;
	}

	public PlantSystem system() {
		return system;
	}

	public double delaySeconds() {
		return delaySeconds;
	}

	/** Deutscher Kurztitel. */
	public String title() {
		return title;
	}

	public String description() {
		return description;
	}

	public String titleKey() {
		return "alarm.atomkraftwerke." + name().toLowerCase(java.util.Locale.ROOT) + ".title";
	}
}
