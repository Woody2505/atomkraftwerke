package dev.dcgn.atomkraftwerke.simulation;

/**
 * Illustrative Parameter des vereinfachten Anlagenmodells (siehe docs/project.md, Abschnitt 6.8).
 * Alle Werte sind didaktisch gewählt und nicht ingenieurwissenschaftlich validiert.
 */
public final class SimulationParameters {
	/** Nennleistung thermisch in MW. */
	public double nominalThermalPowerMw = 3000.0;
	/** Wirkungsgrad Turbine und Generator; Gesamtwirkungsgrad etwa 0,33. */
	public double turbineEfficiency = 0.34;
	public double generatorEfficiency = 0.98;

	/** Sollwerte Primärkreislauf. */
	public double primaryPressureSetpointBar = 155.0;
	public double primaryTemperatureSetpointC = 310.0;
	/** Mittlere Brennstoff- bzw. Kerntemperatur im Nennbetrieb. */
	public double coreTemperatureNominalC = 600.0;
	/** Sekundärtemperatur (Frischdampf) im Nennbetrieb. */
	public double secondaryTemperatureNominalC = 280.0;
	/** Kühlwassertemperatur. */
	public double coolingWaterTemperatureC = 20.0;

	/** Anzahl der Hauptkühlmittelpumpen. */
	public int primaryPumpCount = 4;
	/** Restdurchfluss durch Naturumlauf (relativ). */
	public double naturalCirculationFlow = 0.05;
	public double flowExponent = 0.8;

	/** Reaktivität: Stabwert, kritischer Einfahrgrad, Temperaturkoeffizienten (illustrative Einheit). */
	public double rodWorth = 0.25;
	public double criticalRodInsertion = 0.35;
	public double coreTemperatureCoefficient = -1.0e-4;
	public double moderatorTemperatureCoefficient = -2.0e-4;
	/** Effektive Zeitkonstante der Neutronenkinetik in s. */
	public double effectiveTimeConstantS = 0.2;
	/** Kleine Neutronenquelle (relativ pro s). */
	public double neutronSource = 1.0e-6;
	public double maxNeutronFlux = 2.0;

	/** Nachzerfallswärme: Anteile und Zeitkonstanten (abgestimmt auf die Way-Wigner-Kurve). */
	public double[] decayHeatFractions = {0.0317, 0.0169, 0.0164};
	public double[] decayHeatTimeConstantsS = {6.5, 150.0, 19300.0};

	/** Wärmekapazitäten in MJ/K. */
	public double coreHeatCapacity = 52.0;
	public double primaryHeatCapacity = 2000.0;
	public double secondaryHeatCapacity = 2000.0;

	/** Druckhalter: Druckänderung je K Primärtemperatur, maximale Korrektur, Zeitkonstante. */
	public double pressureTemperatureCoefficientBarPerK = 0.8;
	public double pressurizerMaxCorrectionBar = 8.0;
	/** Heizungen des Druckhalters können Druckabfall stärker ausgleichen als die Sprühung einen Anstieg. */
	public double pressurizerMaxHeaterCorrectionBar = 60.0;
	public double pressurizerTimeConstantS = 30.0;

	/** Pumpen: Hochlaufrate (1/s) und Auslaufzeitkonstante (s). */
	public double pumpRampRate = 0.1;
	public double pumpCoastdownTimeConstantS = 15.0;

	/** Steuerstäbe: Fahrgeschwindigkeit normal und bei Notabschaltung (Anteil pro s). */
	public double rodSpeed = 0.004;
	public double scramRodSpeed = 0.5;
	public double rodStep = 0.05;

	/** Reaktorschutz (illustrative Grenzwerte). */
	public double tripCoreTemperatureC = 690.0;
	public double tripPrimaryPressureBar = 172.0;
	public double tripMinFlow = 0.4;
	public double tripMinFluxForFlowTrip = 0.3;

	/** Schwelle für den Übergang von der Nachkühlung in den abgeschalteten Zustand (Anteil der Nennleistung). */
	public double decayHeatResetThreshold = 0.02;

	/** Numerik. */
	public double timeStepS = 0.1;
	public double minTimeScale = 1.0;
	public double maxTimeScale = 60.0;

	/** Abgeleitete Wärmeübertragungskoeffizienten (MW/K), so gewählt, dass der Nennbetrieb stationär ist. */
	public double coreToPrimaryCoefficient() {
		return nominalThermalPowerMw / (coreTemperatureNominalC - primaryTemperatureSetpointC);
	}

	public double steamGeneratorCoefficient() {
		return nominalThermalPowerMw / (primaryTemperatureSetpointC - secondaryTemperatureNominalC);
	}

	public double condenserCoefficient() {
		return nominalThermalPowerMw / (secondaryTemperatureNominalC - coolingWaterTemperatureC);
	}

	public double totalEfficiency() {
		return turbineEfficiency * generatorEfficiency;
	}

	public double totalDecayFraction() {
		double sum = 0;
		for (double a : decayHeatFractions) {
			sum += a;
		}
		return sum;
	}

	public static SimulationParameters defaults() {
		return new SimulationParameters();
	}
}
