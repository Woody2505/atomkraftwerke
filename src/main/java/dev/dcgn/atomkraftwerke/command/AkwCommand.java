package dev.dcgn.atomkraftwerke.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.dcgn.atomkraftwerke.demo.DemoPlantBuilder;
import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.Scenario;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import dev.dcgn.atomkraftwerke.util.GermanFormat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

/**
 * Operator-Befehl {@code /akw} für Szenarien, Zeitraffer und Bedienung ohne Konsole
 * (siehe docs/project.md, Abschnitt 6.9). Die Bedienkonsolen folgen in M4.
 */
public final class AkwCommand {
	private AkwCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("akw")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("status").executes(AkwCommand::status))
				.then(Commands.literal("szenario")
						.then(Commands.argument("name", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(
										Arrays.stream(Scenario.values()).map(Scenario::commandName), b))
								.executes(AkwCommand::scenario)))
				.then(Commands.literal("zeitraffer")
						.then(Commands.argument("faktor", DoubleArgumentType.doubleArg(1, 60))
								.executes(c -> send(c, ControlCommand.value(CommandType.SET_TIME_SCALE,
										DoubleArgumentType.getDouble(c, "faktor")), "Zeitraffer gesetzt"))))
				.then(Commands.literal("staebe")
						.then(Commands.argument("einfahrgrad", DoubleArgumentType.doubleArg(0, 1))
								.executes(c -> send(c, ControlCommand.value(CommandType.ROD_SET_TARGET,
										DoubleArgumentType.getDouble(c, "einfahrgrad")), "Stabsollwert gesetzt"))))
				.then(Commands.literal("notabschaltung")
						.executes(c -> send(c, ControlCommand.of(CommandType.SCRAM_TRIGGER), "Notabschaltung ausgelöst")))
				.then(Commands.literal("ruecksetzen")
						.executes(c -> send(c, ControlCommand.of(CommandType.SCRAM_RESET), "Rücksetzen angefordert")))
				.then(Commands.literal("quittieren")
						.executes(c -> send(c, ControlCommand.of(CommandType.ALARM_ACKNOWLEDGE_ALL), "Alle Alarme quittiert")))
				.then(Commands.literal("pumpe")
						.then(Commands.argument("nummer", IntegerArgumentType.integer(1, 4))
								.then(Commands.literal("start").executes(c -> send(c, ControlCommand.of(
										CommandType.PRIMARY_PUMP_START, IntegerArgumentType.getInteger(c, "nummer") - 1), "Pumpe gestartet")))
								.then(Commands.literal("stopp").executes(c -> send(c, ControlCommand.of(
										CommandType.PRIMARY_PUMP_STOP, IntegerArgumentType.getInteger(c, "nummer") - 1), "Pumpe gestoppt")))))
				.then(Commands.literal("kuehlwasser")
						.then(Commands.literal("start").executes(c -> send(c, ControlCommand.of(CommandType.COOLING_PUMP_START),
								"Kühlwasserpumpe gestartet")))
						.then(Commands.literal("stopp").executes(c -> send(c, ControlCommand.of(CommandType.COOLING_PUMP_STOP),
								"Kühlwasserpumpe gestoppt"))))
				.then(Commands.literal("demo").executes(AkwCommand::demo)));
	}

	private static int send(CommandContext<CommandSourceStack> c, ControlCommand command, String message) {
		PlantManager.get(c.getSource().getServer()).submit(command);
		c.getSource().sendSuccess(() -> Component.literal(message), true);
		return 1;
	}

	private static int scenario(CommandContext<CommandSourceStack> c) {
		String name = StringArgumentType.getString(c, "name");
		Scenario scenario = Scenario.byCommandName(name);
		if (scenario == null) {
			c.getSource().sendFailure(Component.literal("Unbekanntes Szenario: " + name));
			return 0;
		}
		PlantManager manager = PlantManager.get(c.getSource().getServer());
		manager.submit(ControlCommand.scenario(scenario));
		c.getSource().sendSuccess(() -> Component.literal("Szenario gestartet: " + scenario.commandName()), true);
		return 1;
	}

	private static int status(CommandContext<CommandSourceStack> c) {
		SimulationEngine e = PlantManager.get(c.getSource().getServer()).engine();
		PlantState s = e.state();
		DerivedValues d = e.derived();
		String text = "Betriebszustand: " + s.mode.germanName()
				+ "\nThermische Leistung: " + GermanFormat.number(d.thermalPowerMw, 1) + " MW (thermisch)"
				+ "\nElektrische Leistung: " + GermanFormat.number(d.electricalPowerMw, 1) + " MW (elektrisch)"
				+ "\nKerntemperatur: " + GermanFormat.number(s.coreTemperature, 1) + " °C"
				+ "\nPrimärdruck: " + GermanFormat.number(d.primaryPressureBar, 1) + " bar"
				+ "\nSteuerstäbe: " + GermanFormat.number(s.rodInsertion * 100, 1) + " % eingefahren"
				+ "\nReaktordruckbehälter: " + (e.rpvFormed() ? "gebildet" : "fehlt")
				+ "\nSimulationszeit: " + GermanFormat.duration(s.simulationTime) + ", Zeitraffer "
				+ GermanFormat.number(s.timeScale, 0) + "×";
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int demo(CommandContext<CommandSourceStack> c) {
		CommandSourceStack source = c.getSource();
		BlockPos origin = BlockPos.containing(source.getPosition());
		DemoPlantBuilder.build(source.getLevel(), origin, Direction.NORTH);
		source.sendSuccess(() -> Component.literal("Demonstrationsanlage gebaut bei " + origin.toShortString()), true);
		return 1;
	}
}
