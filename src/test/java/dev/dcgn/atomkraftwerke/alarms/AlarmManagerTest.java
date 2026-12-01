package dev.dcgn.atomkraftwerke.alarms;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlarmManagerTest {
	private final PlantState state = PlantState.nominal(SimulationParameters.defaults());
	private final DerivedValues derived = new DerivedValues();
	private final AlarmManager alarms = new AlarmManager();

	{
		derived.primaryFlow = 1.0;
		derived.coolingFlow = 1.0;
		derived.primaryPressureBar = 155;
		derived.thermalPowerMw = 3000;
		derived.steamGeneratorMw = 3000;
	}

	private void evaluateAt(double t) {
		state.simulationTime = t;
		alarms.evaluate(state, derived);
	}

	@Test
	void respectsDelayAndHysteresis() {
		derived.primaryFlow = 0.85;
		evaluateAt(0);
		evaluateAt(1.0);
		assertFalse(alarms.isActive(AlarmId.COOLANT_FLOW_WARNING), "Ansprechverzögerung");
		evaluateAt(2.5);
		assertTrue(alarms.isActive(AlarmId.COOLANT_FLOW_WARNING));
		derived.primaryFlow = 0.91;
		evaluateAt(3);
		assertTrue(alarms.isActive(AlarmId.COOLANT_FLOW_WARNING), "Hysterese");
		derived.primaryFlow = 0.95;
		evaluateAt(4);
		assertFalse(alarms.isActive(AlarmId.COOLANT_FLOW_WARNING));
	}

	@Test
	void lifecycleUnacknowledgedClearedStaysVisible() {
		state.coreTemperature = 700;
		evaluateAt(0);
		evaluateAt(2);
		assertEquals(AlarmSeverity.CRITICAL, alarms.overallSeverity());
		state.coreTemperature = 600;
		evaluateAt(3);
		assertEquals(AlarmSeverity.NORMAL, alarms.overallSeverity());
		assertTrue(alarms.currentAlarms().stream()
				.anyMatch(a -> a.id == AlarmId.REACTOR_TEMPERATURE_CRITICAL && a.state == AlarmState.CLEARED_UNACKNOWLEDGED));
		alarms.acknowledge(AlarmId.REACTOR_TEMPERATURE_CRITICAL);
		assertTrue(alarms.currentAlarms().stream().noneMatch(a -> a.id == AlarmId.REACTOR_TEMPERATURE_CRITICAL));
		assertTrue(alarms.history().stream().anyMatch(a -> a.id == AlarmId.REACTOR_TEMPERATURE_CRITICAL));
	}

	@Test
	void acknowledgedActiveAlarmGoesToHistoryWhenCleared() {
		state.scramActive = true;
		evaluateAt(0);
		alarms.acknowledgeAll();
		assertEquals(AlarmState.ACTIVE_ACKNOWLEDGED, alarms.currentAlarms().getFirst().state);
		state.scramActive = false;
		evaluateAt(1);
		assertTrue(alarms.currentAlarms().isEmpty());
		assertEquals(AlarmState.CLEARED, alarms.history().getFirst().state);
	}

	@Test
	void overallSeverityIsMaximum() {
		state.scramActive = true;
		state.turbineOnline = false;
		evaluateAt(0);
		assertEquals(AlarmSeverity.SHUTDOWN, alarms.overallSeverity());
		assertEquals(AlarmId.EMERGENCY_SHUTDOWN, alarms.currentAlarms().getFirst().id);
	}
}
