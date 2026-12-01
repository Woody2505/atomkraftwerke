package dev.dcgn.atomkraftwerke.cooling;

import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;

/**
 * Pumpen, Durchfluss, Wärmeströme und Temperaturen der drei Kreisläufe sowie der Primärdruck
 * (siehe docs/project.md, Abschnitt 6.3).
 */
public final class ThermalHydraulics {
	/** Aufwärmspanne des Kühlmittels im Kern bei Nennleistung und Nenndurchfluss in K. */
	public static final double NOMINAL_CORE_DELTA_T = 35.0;

	private ThermalHydraulics() {
	}

	public static double primaryFlow(PlantState s, SimulationParameters p) {
		double sum = 0;
		for (double w : s.pumpSpeed) {
			sum += w;
		}
		return Math.max(sum / s.pumpSpeed.length, p.naturalCirculationFlow);
	}

	public static double transferFactor(double flow, SimulationParameters p) {
		return Math.pow(Math.max(0, flow), p.flowExponent);
	}

	public static void derive(PlantState s, SimulationParameters p, DerivedValues d) {
		d.primaryFlow = primaryFlow(s, p);
		d.coolingFlow = s.coolingPumpSpeed;
		double fp = transferFactor(d.primaryFlow, p);
		double fc = transferFactor(d.coolingFlow, p);
		d.coreToPrimaryMw = p.coreToPrimaryCoefficient() * fp * (s.coreTemperature - s.primaryTemperature);
		d.steamGeneratorMw = p.steamGeneratorCoefficient() * fp * (s.primaryTemperature - s.secondaryTemperature);
		d.heatRejectionMw = p.condenserCoefficient() * fc * (s.secondaryTemperature - p.coolingWaterTemperatureC);
		double rawPressure = p.primaryPressureSetpointBar
				+ p.pressureTemperatureCoefficientBarPerK * (s.primaryTemperature - p.primaryTemperatureSetpointC);
		d.primaryPressureBar = Math.max(1.0, rawPressure - s.pressurizerCorrectionBar);
		double deltaT = NOMINAL_CORE_DELTA_T * (d.coreToPrimaryMw / p.nominalThermalPowerMw) / d.primaryFlow;
		deltaT = Math.max(0, Math.min(120, deltaT));
		d.coreInletTemperature = s.primaryTemperature - deltaT / 2;
		d.coreOutletTemperature = s.primaryTemperature + deltaT / 2;
	}

	public static void step(PlantState s, SimulationParameters p, DerivedValues d, double dt) {
		// Hauptkühlmittelpumpen
		for (int i = 0; i < s.pumpSpeed.length; i++) {
			if (s.pumpRunning[i]) {
				double diff = s.pumpTargetSpeed[i] - s.pumpSpeed[i];
				double max = p.pumpRampRate * dt;
				if (diff < 0) {
					// Abbremsen folgt der Schwungmasse, aber höchstens bis zum Sollwert
					double coast = -s.pumpSpeed[i] / p.pumpCoastdownTimeConstantS * dt;
					s.pumpSpeed[i] += Math.max(diff, coast);
				} else {
					s.pumpSpeed[i] += Math.min(diff, max);
				}
			} else {
				s.pumpSpeed[i] -= s.pumpSpeed[i] / p.pumpCoastdownTimeConstantS * dt;
				if (s.pumpSpeed[i] < 1e-4) {
					s.pumpSpeed[i] = 0;
				}
			}
			s.pumpSpeed[i] = clamp(s.pumpSpeed[i], 0, 1);
		}
		// Kühlwasserpumpe
		if (s.coolingPumpRunning) {
			s.coolingPumpSpeed = Math.min(1.0, s.coolingPumpSpeed + p.pumpRampRate * dt);
		} else {
			s.coolingPumpSpeed -= s.coolingPumpSpeed / p.pumpCoastdownTimeConstantS * dt;
			if (s.coolingPumpSpeed < 1e-4) {
				s.coolingPumpSpeed = 0;
			}
		}

		// Wärmebilanzen
		s.coreTemperature += (d.thermalPowerMw - d.coreToPrimaryMw) / p.coreHeatCapacity * dt;
		s.primaryTemperature += (d.coreToPrimaryMw - d.steamGeneratorMw) / p.primaryHeatCapacity * dt;
		s.secondaryTemperature += (d.steamGeneratorMw - d.heatRejectionMw) / p.secondaryHeatCapacity * dt;
		s.coreTemperature = clamp(s.coreTemperature, p.coolingWaterTemperatureC, 3000);
		s.primaryTemperature = clamp(s.primaryTemperature, p.coolingWaterTemperatureC, 400);
		s.secondaryTemperature = clamp(s.secondaryTemperature, p.coolingWaterTemperatureC, 400);

		// Druckhalter führt die Korrektur begrenzt dem Druckfehler nach
		double rawError = p.pressureTemperatureCoefficientBarPerK * (s.primaryTemperature - p.primaryTemperatureSetpointC);
		double target = clamp(rawError, -p.pressurizerMaxHeaterCorrectionBar, p.pressurizerMaxCorrectionBar);
		s.pressurizerCorrectionBar += (target - s.pressurizerCorrectionBar) / p.pressurizerTimeConstantS * dt;
	}

	static double clamp(double v, double lo, double hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}
}
