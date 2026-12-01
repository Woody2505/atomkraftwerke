package dev.dcgn.atomkraftwerke.reactor;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;

/**
 * Reaktivität, Neutronenfluss, Steuerstäbe und Nachzerfallswärme (siehe docs/project.md, Abschnitt 6.3).
 *
 * <p>Abweichend von der ursprünglichen Skizze wirkt die Temperaturrückkopplung über zwei Anteile:
 * einen kleinen Brennstoffanteil (Kerntemperatur) und einen größeren Moderatoranteil (Primärtemperatur).
 * Dadurch steigt bei verminderter Kühlung die Kerntemperatur, während die Leistung leicht sinkt.</p>
 */
public final class ReactorPhysics {
	private ReactorPhysics() {
	}

	public static double reactivity(PlantState s, SimulationParameters p) {
		return p.rodWorth * (p.criticalRodInsertion - s.rodInsertion)
				+ p.coreTemperatureCoefficient * (s.coreTemperature - p.coreTemperatureNominalC)
				+ p.moderatorTemperatureCoefficient * (s.primaryTemperature - p.primaryTemperatureSetpointC);
	}

	/** Berechnet Reaktivität und Leistungen für den aktuellen Zustand. */
	public static void derive(PlantState s, SimulationParameters p, DerivedValues d) {
		d.reactivity = reactivity(s, p);
		double decay = 0;
		for (double g : s.decayHeatGroupsMw) {
			decay += g;
		}
		d.decayHeatMw = decay;
		d.fissionPowerMw = (1.0 - p.totalDecayFraction()) * s.neutronFlux * p.nominalThermalPowerMw;
		d.thermalPowerMw = d.fissionPowerMw + decay;
	}

	/** Ein Euler-Schritt für Steuerstäbe, Neutronenfluss und Nachzerfallsgruppen. */
	public static void step(PlantState s, SimulationParameters p, DerivedValues d, double dt) {
		// Steuerstäbe
		if (s.scramActive) {
			s.rodTarget = 1.0;
			s.rodInsertion = Math.min(1.0, s.rodInsertion + p.scramRodSpeed * dt);
		} else {
			double diff = s.rodTarget - s.rodInsertion;
			double maxMove = p.rodSpeed * dt;
			s.rodInsertion += Math.max(-maxMove, Math.min(maxMove, diff));
		}
		s.rodInsertion = clamp(s.rodInsertion, 0, 1);

		// Neutronenfluss
		double dn = d.reactivity / p.effectiveTimeConstantS * s.neutronFlux + p.neutronSource;
		s.neutronFlux = clamp(s.neutronFlux + dn * dt, 0, p.maxNeutronFlux);

		// Nachzerfallswärme
		for (int i = 0; i < s.decayHeatGroupsMw.length; i++) {
			double source = p.decayHeatFractions[i] * s.neutronFlux * p.nominalThermalPowerMw;
			double tau = p.decayHeatTimeConstantsS[i];
			s.decayHeatGroupsMw[i] = Math.max(0, s.decayHeatGroupsMw[i] + (source - s.decayHeatGroupsMw[i]) / tau * dt);
		}
	}

	static double clamp(double v, double lo, double hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}
}
