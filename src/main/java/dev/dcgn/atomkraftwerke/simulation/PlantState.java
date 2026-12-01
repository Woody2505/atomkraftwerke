package dev.dcgn.atomkraftwerke.simulation;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * Veränderlicher Zustand einer Anlage (siehe docs/project.md, Abschnitt 6.2).
 * Enthält nur Zustandsgrößen; abgeleitete Größen stehen in {@link DerivedValues}.
 */
public final class PlantState {
	/** Version des gespeicherten Formats. */
	public static final int FORMAT_VERSION = 1;

	public double rodInsertion;
	public double rodTarget;
	public double neutronFlux;
	public double[] decayHeatGroupsMw;
	public double coreTemperature;
	public double primaryTemperature;
	public double pressurizerCorrectionBar;
	public double[] pumpSpeed;
	public double[] pumpTargetSpeed;
	public boolean[] pumpRunning;
	public double secondaryTemperature;
	public double coolingPumpSpeed;
	public boolean coolingPumpRunning;
	public boolean scramActive;
	public boolean turbineOnline;
	public OperatingMode mode;
	public double simulationTime;
	public double timeScale;
	/** Simulationszeit, bis zu der die Meldung „Kühlmittelfluss wiederhergestellt“ aktiv bleibt. */
	public double coolingRestoredUntil = -1;

	private PlantState(int pumps, int decayGroups) {
		decayHeatGroupsMw = new double[decayGroups];
		pumpSpeed = new double[pumps];
		pumpTargetSpeed = new double[pumps];
		pumpRunning = new boolean[pumps];
	}

	/** Stationärer Nennbetrieb. */
	public static PlantState nominal(SimulationParameters p) {
		PlantState s = new PlantState(p.primaryPumpCount, p.decayHeatFractions.length);
		s.rodInsertion = p.criticalRodInsertion;
		s.rodTarget = p.criticalRodInsertion;
		s.neutronFlux = 1.0;
		for (int i = 0; i < p.decayHeatFractions.length; i++) {
			s.decayHeatGroupsMw[i] = p.decayHeatFractions[i] * p.nominalThermalPowerMw;
		}
		s.coreTemperature = p.coreTemperatureNominalC;
		s.primaryTemperature = p.primaryTemperatureSetpointC;
		s.secondaryTemperature = p.secondaryTemperatureNominalC;
		Arrays.fill(s.pumpSpeed, 1.0);
		Arrays.fill(s.pumpTargetSpeed, 1.0);
		Arrays.fill(s.pumpRunning, true);
		s.coolingPumpSpeed = 1.0;
		s.coolingPumpRunning = true;
		s.turbineOnline = true;
		s.mode = OperatingMode.POWER_OPERATION;
		s.timeScale = 1.0;
		return s;
	}

	public PlantState copy() {
		PlantState c = new PlantState(pumpSpeed.length, decayHeatGroupsMw.length);
		c.copyFrom(this);
		return c;
	}

	public void copyFrom(PlantState o) {
		rodInsertion = o.rodInsertion;
		rodTarget = o.rodTarget;
		neutronFlux = o.neutronFlux;
		decayHeatGroupsMw = o.decayHeatGroupsMw.clone();
		coreTemperature = o.coreTemperature;
		primaryTemperature = o.primaryTemperature;
		pressurizerCorrectionBar = o.pressurizerCorrectionBar;
		pumpSpeed = o.pumpSpeed.clone();
		pumpTargetSpeed = o.pumpTargetSpeed.clone();
		pumpRunning = o.pumpRunning.clone();
		secondaryTemperature = o.secondaryTemperature;
		coolingPumpSpeed = o.coolingPumpSpeed;
		coolingPumpRunning = o.coolingPumpRunning;
		scramActive = o.scramActive;
		turbineOnline = o.turbineOnline;
		mode = o.mode;
		simulationTime = o.simulationTime;
		timeScale = o.timeScale;
		coolingRestoredUntil = o.coolingRestoredUntil;
	}

	/** Prüft, ob alle Größen endlich sind. */
	public boolean isFinite() {
		double sum = rodInsertion + rodTarget + neutronFlux + coreTemperature + primaryTemperature
				+ pressurizerCorrectionBar + secondaryTemperature + coolingPumpSpeed + simulationTime + timeScale;
		for (double d : decayHeatGroupsMw) {
			sum += d;
		}
		for (double d : pumpSpeed) {
			sum += d;
		}
		return Double.isFinite(sum);
	}

	public void write(DataOutputStream out) throws IOException {
		out.writeInt(FORMAT_VERSION);
		out.writeDouble(rodInsertion);
		out.writeDouble(rodTarget);
		out.writeDouble(neutronFlux);
		out.writeInt(decayHeatGroupsMw.length);
		for (double d : decayHeatGroupsMw) {
			out.writeDouble(d);
		}
		out.writeDouble(coreTemperature);
		out.writeDouble(primaryTemperature);
		out.writeDouble(pressurizerCorrectionBar);
		out.writeInt(pumpSpeed.length);
		for (int i = 0; i < pumpSpeed.length; i++) {
			out.writeDouble(pumpSpeed[i]);
			out.writeDouble(pumpTargetSpeed[i]);
			out.writeBoolean(pumpRunning[i]);
		}
		out.writeDouble(secondaryTemperature);
		out.writeDouble(coolingPumpSpeed);
		out.writeBoolean(coolingPumpRunning);
		out.writeBoolean(scramActive);
		out.writeBoolean(turbineOnline);
		out.writeInt(mode.ordinal());
		out.writeDouble(simulationTime);
		out.writeDouble(timeScale);
		out.writeDouble(coolingRestoredUntil);
	}

	public static PlantState read(DataInputStream in) throws IOException {
		int version = in.readInt();
		if (version != FORMAT_VERSION) {
			throw new IOException("Unbekannte Formatversion " + version);
		}
		double rod = in.readDouble();
		double rodTarget = in.readDouble();
		double flux = in.readDouble();
		int groups = in.readInt();
		if (groups < 0 || groups > 16) {
			throw new IOException("Ungültige Anzahl Nachzerfallsgruppen");
		}
		double[] decay = new double[groups];
		for (int i = 0; i < groups; i++) {
			decay[i] = in.readDouble();
		}
		double core = in.readDouble();
		double primary = in.readDouble();
		double pressurizer = in.readDouble();
		int pumps = in.readInt();
		if (pumps < 0 || pumps > 16) {
			throw new IOException("Ungültige Pumpenanzahl");
		}
		PlantState s = new PlantState(pumps, groups);
		s.rodInsertion = rod;
		s.rodTarget = rodTarget;
		s.neutronFlux = flux;
		s.decayHeatGroupsMw = decay;
		s.coreTemperature = core;
		s.primaryTemperature = primary;
		s.pressurizerCorrectionBar = pressurizer;
		for (int i = 0; i < pumps; i++) {
			s.pumpSpeed[i] = in.readDouble();
			s.pumpTargetSpeed[i] = in.readDouble();
			s.pumpRunning[i] = in.readBoolean();
		}
		s.secondaryTemperature = in.readDouble();
		s.coolingPumpSpeed = in.readDouble();
		s.coolingPumpRunning = in.readBoolean();
		s.scramActive = in.readBoolean();
		s.turbineOnline = in.readBoolean();
		int mode = in.readInt();
		OperatingMode[] modes = OperatingMode.values();
		s.mode = modes[Math.max(0, Math.min(modes.length - 1, mode))];
		s.simulationTime = in.readDouble();
		s.timeScale = in.readDouble();
		s.coolingRestoredUntil = in.readDouble();
		return s;
	}
}
