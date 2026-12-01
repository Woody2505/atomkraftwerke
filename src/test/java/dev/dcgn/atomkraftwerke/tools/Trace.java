package dev.dcgn.atomkraftwerke.tools;

import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.Scenario;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;

/** Diagnosewerkzeug: gibt den Verlauf eines Szenarios aus. Aufruf mit Szenarioname oder "restart"/"rods". */
public final class Trace {
	public static void main(String[] args) {
		SimulationEngine e = SimulationEngine.nominal();
		String what = args.length > 0 ? args[0] : "restart";
		int total = args.length > 1 ? Integer.parseInt(args[1]) : 600;
		int every = args.length > 2 ? Integer.parseInt(args[2]) : 10;
		switch (what) {
			case "restart" -> {
				e.apply(ControlCommand.of(CommandType.SCRAM_TRIGGER));
				e.advanceSimulationTime(1200);
				System.out.println("reset=" + e.apply(ControlCommand.of(CommandType.SCRAM_RESET)));
				e.apply(ControlCommand.value(CommandType.ROD_SET_TARGET, e.params().criticalRodInsertion));
			}
			case "rods" -> e.apply(ControlCommand.value(CommandType.ROD_SET_TARGET, 0.45));
			default -> e.apply(ControlCommand.scenario(Scenario.valueOf(what)));
		}
		System.out.println("t\tmode\th\tn\trho\tPth\tPdec\tTK\tTP\tTS\tp\tflow\tPel\talarm");
		for (int t = 0; t <= total; t++) {
			if (t % every == 0) {
				var s = e.state();
				var d = e.derived();
				System.out.printf("%d\t%s\t%.3f\t%.4f\t%.4f\t%.0f\t%.0f\t%.1f\t%.1f\t%.1f\t%.1f\t%.3f\t%.0f\t%s%n", t, s.mode, s.rodInsertion,
						s.neutronFlux, d.reactivity, d.thermalPowerMw, d.decayHeatMw, s.coreTemperature, s.primaryTemperature,
						s.secondaryTemperature, d.primaryPressureBar, d.primaryFlow, d.electricalPowerMw, e.alarms().overallSeverity());
			}
			e.advanceSimulationTime(1);
		}
	}
}
