package dev.dcgn.atomkraftwerke.energy;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;

/** Turbine, Generator, Wirkungsgrad und Abwärme (siehe docs/project.md, Abschnitt 6.3). */
public final class PowerConversion {
	/** Unterhalb dieses Neutronenflusses bleibt die Turbine vom Netz. */
	public static final double TURBINE_MIN_FLUX = 0.15;

	private PowerConversion() {
	}

	public static void derive(PlantState s, SimulationParameters p, DerivedValues d) {
		double q = Math.max(0, d.heatRejectionMw);
		if (s.turbineOnline) {
			d.mechanicalPowerMw = p.turbineEfficiency * q;
			d.electricalPowerMw = p.generatorEfficiency * d.mechanicalPowerMw;
		} else {
			d.mechanicalPowerMw = 0;
			d.electricalPowerMw = 0;
		}
		d.wasteHeatMw = q - d.electricalPowerMw;
	}

	/** Turbine geht bei einer Notabschaltung vom Netz und kehrt bei ausreichender Leistung zurück. */
	public static void updateTurbine(PlantState s) {
		if (s.scramActive) {
			s.turbineOnline = false;
		} else if (!s.turbineOnline && s.neutronFlux > TURBINE_MIN_FLUX) {
			s.turbineOnline = true;
		} else if (s.turbineOnline && s.neutronFlux < TURBINE_MIN_FLUX * 0.5) {
			s.turbineOnline = false;
		}
	}
}
