package dev.dcgn.atomkraftwerke.simulation;

/** Feste Reihenfolge der Messwerte im Snapshot (siehe docs/project.md, Abschnitt 12.4). */
public enum Measurement {
	NEUTRON_FLUX,
	REACTIVITY,
	ROD_INSERTION,
	ROD_TARGET,
	THERMAL_POWER,
	FISSION_POWER,
	DECAY_HEAT,
	CORE_TEMPERATURE,
	PRIMARY_TEMPERATURE,
	CORE_INLET_TEMPERATURE,
	CORE_OUTLET_TEMPERATURE,
	PRIMARY_PRESSURE,
	PRIMARY_FLOW,
	PUMP_1_SPEED,
	PUMP_2_SPEED,
	PUMP_3_SPEED,
	PUMP_4_SPEED,
	SECONDARY_TEMPERATURE,
	STEAM_GENERATOR_POWER,
	HEAT_REJECTION,
	COOLING_FLOW,
	MECHANICAL_POWER,
	ELECTRICAL_POWER,
	WASTE_HEAT;

	public static final int COUNT = values().length;
	public static final int SNAPSHOT_PUMPS = 4;

	public static Measurement pump(int index) {
		return values()[PUMP_1_SPEED.ordinal() + index];
	}
}
