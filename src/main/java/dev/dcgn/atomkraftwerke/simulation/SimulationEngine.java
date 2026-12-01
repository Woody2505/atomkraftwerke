package dev.dcgn.atomkraftwerke.simulation;

import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import dev.dcgn.atomkraftwerke.alarms.AlarmInstance;
import dev.dcgn.atomkraftwerke.alarms.AlarmManager;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.cooling.ThermalHydraulics;
import dev.dcgn.atomkraftwerke.energy.PowerConversion;
import dev.dcgn.atomkraftwerke.reactor.ReactorPhysics;
import dev.dcgn.atomkraftwerke.reactor.ReactorProtection;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/**
 * Simulationskern einer Anlage: fester Zeitschritt, Unterschritte für den Zeitraffer,
 * Befehlswarteschlange, Reaktorschutz, Betriebszustände und Alarme.
 * Enthält keine Minecraft-Klassen.
 */
public final class SimulationEngine {
	/** Trendgrößen, die serverseitig mit 1 Hz Simulationszeit gespeichert werden. */
	public static final Measurement[] TREND_MEASUREMENTS = {
			Measurement.THERMAL_POWER, Measurement.ELECTRICAL_POWER, Measurement.CORE_TEMPERATURE,
			Measurement.PRIMARY_TEMPERATURE, Measurement.PRIMARY_FLOW, Measurement.DECAY_HEAT
	};
	public static final int TREND_CAPACITY = 300;

	private final SimulationParameters params;
	private final PlantState state;
	private final DerivedValues derived = new DerivedValues();
	private final AlarmManager alarms = new AlarmManager();
	private final Deque<ControlCommand> queue = new ArrayDeque<>();
	private final TrendHistory[] trends = new TrendHistory[TREND_MEASUREMENTS.length];
	private Consumer<String> logger = msg -> { };
	private String lastTripReason;
	private double nextTrendSample;
	private boolean rpvFormed = true;

	public SimulationEngine(SimulationParameters params, PlantState state) {
		this.params = params;
		this.state = state;
		for (int i = 0; i < trends.length; i++) {
			trends[i] = new TrendHistory(TREND_CAPACITY);
		}
		updateDerived();
	}

	public static SimulationEngine nominal() {
		SimulationParameters p = SimulationParameters.defaults();
		return new SimulationEngine(p, PlantState.nominal(p));
	}

	public void setLogger(Consumer<String> logger) {
		this.logger = logger;
	}

	public SimulationParameters params() {
		return params;
	}

	public PlantState state() {
		return state;
	}

	public DerivedValues derived() {
		return derived;
	}

	public AlarmManager alarms() {
		return alarms;
	}

	public String lastTripReason() {
		return lastTripReason;
	}

	public TrendHistory trend(Measurement m) {
		for (int i = 0; i < TREND_MEASUREMENTS.length; i++) {
			if (TREND_MEASUREMENTS[i] == m) {
				return trends[i];
			}
		}
		return null;
	}

	/** Ob der Reaktordruckbehälter als Multiblock gebildet ist. Ohne RDB ist kein Anfahren möglich. */
	public void setRpvFormed(boolean formed) {
		this.rpvFormed = formed;
	}

	public boolean rpvFormed() {
		return rpvFormed;
	}

	public void submit(ControlCommand command) {
		queue.addLast(command);
	}

	/**
	 * Schreitet um eine reale Zeitspanne fort; der Zeitraffer vervielfacht sie.
	 * Der Schritt wird in Unterschritte von höchstens {@link SimulationParameters#timeStepS} zerlegt.
	 */
	public void tick(double realSeconds) {
		applyCommands();
		double total = realSeconds * state.timeScale;
		int steps = Math.max(1, (int) Math.ceil(total / params.timeStepS - 1e-9));
		double dt = total / steps;
		for (int i = 0; i < steps; i++) {
			step(dt);
		}
	}

	/** Schreitet um eine Simulationszeit fort, unabhängig vom Zeitraffer. */
	public void advanceSimulationTime(double simSeconds) {
		applyCommands();
		int steps = Math.max(1, (int) Math.ceil(simSeconds / params.timeStepS - 1e-9));
		double dt = simSeconds / steps;
		for (int i = 0; i < steps; i++) {
			step(dt);
		}
	}

	private void step(double dt) {
		PlantState backup = state.copy();
		updateDerived();
		String trip = ReactorProtection.checkTrip(state, params, derived);
		if (trip != null) {
			triggerScram(trip);
		}
		if (!rpvFormed && !state.scramActive) {
			// Ohne vollständigen Reaktordruckbehälter bleiben die Stäbe eingefahren.
			state.rodTarget = 1.0;
		}
		ReactorPhysics.step(state, params, derived, dt);
		ThermalHydraulics.step(state, params, derived, dt);
		state.simulationTime += dt;
		if (!state.isFinite()) {
			state.copyFrom(backup);
			logger.accept("Simulation: ungültiger Zustand (NaN/Infinity), letzter gültiger Zustand wiederhergestellt");
			updateDerived();
			return;
		}
		PowerConversion.updateTurbine(state);
		updateDerived();
		updateMode();
		alarms.evaluate(state, derived);
		updateMode();
		sampleTrends();
	}

	private void sampleTrends() {
		if (state.simulationTime + 1e-9 < nextTrendSample) {
			return;
		}
		nextTrendSample = Math.floor(state.simulationTime) + 1.0;
		for (int i = 0; i < TREND_MEASUREMENTS.length; i++) {
			trends[i].add(value(TREND_MEASUREMENTS[i]));
		}
	}

	private void updateDerived() {
		ReactorPhysics.derive(state, params, derived);
		ThermalHydraulics.derive(state, params, derived);
		PowerConversion.derive(state, params, derived);
	}

	private void updateMode() {
		if (state.scramActive) {
			state.mode = state.rodInsertion >= 0.999 ? OperatingMode.DECAY_HEAT_REMOVAL : OperatingMode.SCRAM;
		} else if (state.rodInsertion >= 0.99 && state.rodTarget >= 0.99 && state.neutronFlux < 0.05) {
			state.mode = OperatingMode.SHUTDOWN;
		} else if (state.neutronFlux < 0.1) {
			state.mode = OperatingMode.STARTUP;
		} else if (alarms.overallSeverity().ordinal() >= AlarmSeverity.WARNING.ordinal()) {
			state.mode = OperatingMode.ABNORMAL;
		} else {
			state.mode = OperatingMode.POWER_OPERATION;
		}
	}

	private void triggerScram(String reason) {
		if (state.scramActive) {
			return;
		}
		state.scramActive = true;
		state.rodTarget = 1.0;
		lastTripReason = reason;
		logger.accept("Notabschaltung: " + reason);
	}

	private void applyCommands() {
		ControlCommand c;
		while ((c = queue.pollFirst()) != null) {
			apply(c);
		}
		updateDerived();
		updateMode();
	}

	/** Wendet einen Befehl sofort an. Gibt zurück, ob er angenommen wurde (Verriegelungen). */
	public boolean apply(ControlCommand c) {
		int pumps = state.pumpSpeed.length;
		switch (c.type()) {
			case ROD_INSERT_STEP -> state.rodTarget = Math.min(1.0, state.rodTarget + params.rodStep);
			case ROD_WITHDRAW_STEP -> {
				if (state.scramActive || !rpvFormed) {
					return false;
				}
				state.rodTarget = Math.max(0.0, state.rodTarget - params.rodStep);
			}
			case ROD_SET_TARGET -> {
				double v = c.value();
				if (!Double.isFinite(v) || v < 0 || v > 1) {
					return false;
				}
				if ((state.scramActive || !rpvFormed) && v < state.rodTarget) {
					return false;
				}
				state.rodTarget = v;
			}
			case SCRAM_TRIGGER -> triggerScram("Manuelle Auslösung");
			case SCRAM_RESET -> {
				if (state.mode != OperatingMode.DECAY_HEAT_REMOVAL
						|| derived.decayHeatMw > params.decayHeatResetThreshold * params.nominalThermalPowerMw) {
					return false;
				}
				state.scramActive = false;
				state.rodTarget = 1.0;
			}
			case PRIMARY_PUMP_START -> {
				if (c.index() < 0 || c.index() >= pumps) {
					return false;
				}
				state.pumpRunning[c.index()] = true;
				if (state.pumpTargetSpeed[c.index()] <= 0) {
					state.pumpTargetSpeed[c.index()] = 1.0;
				}
			}
			case PRIMARY_PUMP_STOP, PRIMARY_PUMP_TRIP -> {
				if (c.index() < 0 || c.index() >= pumps) {
					return false;
				}
				state.pumpRunning[c.index()] = false;
			}
			case PRIMARY_PUMP_SET_SPEED -> {
				if (c.index() < 0 || c.index() >= pumps || !Double.isFinite(c.value()) || c.value() < 0 || c.value() > 1) {
					return false;
				}
				state.pumpTargetSpeed[c.index()] = c.value();
			}
			case COOLING_PUMP_START -> state.coolingPumpRunning = true;
			case COOLING_PUMP_STOP -> state.coolingPumpRunning = false;
			case ALARM_ACKNOWLEDGE -> {
				AlarmId[] ids = AlarmId.values();
				if (c.index() < 0 || c.index() >= ids.length) {
					return false;
				}
				return alarms.acknowledge(ids[c.index()]);
			}
			case ALARM_ACKNOWLEDGE_ALL -> alarms.acknowledgeAll();
			case SET_TIME_SCALE -> {
				if (!Double.isFinite(c.value())) {
					return false;
				}
				state.timeScale = Math.max(params.minTimeScale, Math.min(params.maxTimeScale, c.value()));
			}
			case SCENARIO -> {
				Scenario[] all = Scenario.values();
				if (c.index() < 0 || c.index() >= all.length) {
					return false;
				}
				applyScenario(all[c.index()]);
			}
		}
		return true;
	}

	private void applyScenario(Scenario scenario) {
		int pumps = state.pumpSpeed.length;
		switch (scenario) {
			case NORMAL -> {
				PlantState fresh = PlantState.nominal(params);
				fresh.simulationTime = state.simulationTime;
				fresh.timeScale = state.timeScale;
				state.copyFrom(fresh);
				alarms.reset();
				lastTripReason = null;
			}
			case REDUCED_FLOW -> Arrays.fill(state.pumpTargetSpeed, 0.85);
			case PUMP_TRIP -> state.pumpRunning[0] = false;
			case TEMPERATURE_RISE -> {
				state.pumpRunning[0] = false;
				if (pumps > 1) {
					state.pumpRunning[1] = false;
				}
			}
			case ROD_INSERTION -> {
				if (!state.scramActive) {
					state.rodTarget = Math.min(1.0, state.rodTarget + 0.1);
				}
			}
			case SCRAM -> triggerScram("Manuelle Auslösung (Szenario)");
			case RESTORE_COOLING -> {
				Arrays.fill(state.pumpRunning, true);
				Arrays.fill(state.pumpTargetSpeed, 1.0);
				state.coolingPumpRunning = true;
			}
			case CONDENSER_COOLING_LOSS -> state.coolingPumpRunning = false;
		}
	}

	public float value(Measurement m) {
		PlantState s = state;
		DerivedValues d = derived;
		double v = switch (m) {
			case NEUTRON_FLUX -> s.neutronFlux;
			case REACTIVITY -> d.reactivity;
			case ROD_INSERTION -> s.rodInsertion;
			case ROD_TARGET -> s.rodTarget;
			case THERMAL_POWER -> d.thermalPowerMw;
			case FISSION_POWER -> d.fissionPowerMw;
			case DECAY_HEAT -> d.decayHeatMw;
			case CORE_TEMPERATURE -> s.coreTemperature;
			case PRIMARY_TEMPERATURE -> s.primaryTemperature;
			case CORE_INLET_TEMPERATURE -> d.coreInletTemperature;
			case CORE_OUTLET_TEMPERATURE -> d.coreOutletTemperature;
			case PRIMARY_PRESSURE -> d.primaryPressureBar;
			case PRIMARY_FLOW -> d.primaryFlow;
			case PUMP_1_SPEED, PUMP_2_SPEED, PUMP_3_SPEED, PUMP_4_SPEED -> {
				int i = m.ordinal() - Measurement.PUMP_1_SPEED.ordinal();
				yield i < s.pumpSpeed.length ? s.pumpSpeed[i] : 0;
			}
			case SECONDARY_TEMPERATURE -> s.secondaryTemperature;
			case STEAM_GENERATOR_POWER -> d.steamGeneratorMw;
			case HEAT_REJECTION -> d.heatRejectionMw;
			case COOLING_FLOW -> d.coolingFlow;
			case MECHANICAL_POWER -> d.mechanicalPowerMw;
			case ELECTRICAL_POWER -> d.electricalPowerMw;
			case WASTE_HEAT -> d.wasteHeatMw;
		};
		return (float) v;
	}

	public PlantSnapshot snapshot(int plantId, long sequence) {
		float[] values = new float[Measurement.COUNT];
		for (Measurement m : Measurement.values()) {
			values[m.ordinal()] = value(m);
		}
		int flags = 0;
		if (state.scramActive) {
			flags |= PlantSnapshot.FLAG_SCRAM;
		}
		if (state.turbineOnline) {
			flags |= PlantSnapshot.FLAG_TURBINE_ONLINE;
		}
		if (state.coolingPumpRunning) {
			flags |= PlantSnapshot.FLAG_COOLING_PUMP_RUNNING;
		}
		if (rpvFormed) {
			flags |= PlantSnapshot.FLAG_RPV_FORMED;
		}
		for (int i = 0; i < Math.min(state.pumpRunning.length, Measurement.SNAPSHOT_PUMPS); i++) {
			if (state.pumpRunning[i]) {
				flags |= PlantSnapshot.FLAG_PUMP_RUNNING_0 << i;
			}
		}
		List<PlantSnapshot.AlarmEntry> list = new ArrayList<>();
		for (AlarmInstance inst : alarms.currentAlarms()) {
			list.add(new PlantSnapshot.AlarmEntry(inst.id, inst.state, inst.raisedAt));
		}
		return new PlantSnapshot(plantId, sequence, state.simulationTime, (float) state.timeScale, state.mode,
				alarms.overallSeverity(), flags, values, List.copyOf(list));
	}

	/** Serialisiert Zustand und Alarme (für die Weltspeicherung). */
	public byte[] save() {
		try {
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			DataOutputStream out = new DataOutputStream(bytes);
			state.write(out);
			alarms.write(out);
			out.flush();
			return bytes.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Stellt Zustand und Alarme wieder her. */
	public static SimulationEngine load(SimulationParameters params, byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		PlantState state = PlantState.read(in);
		if (state.pumpSpeed.length != params.primaryPumpCount
				|| state.decayHeatGroupsMw.length != params.decayHeatFractions.length) {
			throw new IOException("Gespeicherter Zustand passt nicht zu den Parametern");
		}
		SimulationEngine engine = new SimulationEngine(params, state);
		engine.alarms.read(in);
		engine.nextTrendSample = Math.floor(state.simulationTime) + 1.0;
		return engine;
	}
}
