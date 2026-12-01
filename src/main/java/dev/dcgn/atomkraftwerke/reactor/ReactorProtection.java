package dev.dcgn.atomkraftwerke.reactor;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;

/** Vereinfachter, immer aktiver Reaktorschutz (siehe docs/project.md, Abschnitt 6.7). */
public final class ReactorProtection {
	private ReactorProtection() {
	}

	/** Gibt den Auslösegrund zurück oder {@code null}, wenn keine Grenze verletzt ist. */
	public static String checkTrip(PlantState s, SimulationParameters p, DerivedValues d) {
		if (s.scramActive) {
			return null;
		}
		if (s.coreTemperature > p.tripCoreTemperatureC) {
			return "Kerntemperatur über Grenzwert";
		}
		if (d.primaryPressureBar > p.tripPrimaryPressureBar) {
			return "Primärdruck über Grenzwert";
		}
		if (d.primaryFlow < p.tripMinFlow && s.neutronFlux > p.tripMinFluxForFlowTrip) {
			return "Primärdurchfluss unter Grenzwert";
		}
		return null;
	}
}
