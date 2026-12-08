package dev.dcgn.atomkraftwerke.simulation.server;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.alarms.AlarmInstance;
import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.networking.PlantSnapshotPayload;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verbindet Simulationskern und Minecraft: hält die (einzige) Anlage der Welt, ruft die Simulation
 * im Server-Tick auf, speichert den Zustand und verteilt Snapshots (docs/project.md Abschnitt 12, M5).
 */
public final class PlantManager {
	/** Eine Anlage pro Welt (Entscheidung E9); das Datenmodell trägt trotzdem eine Anlagen-ID. */
	public static final int PLANT_ID = 0;
	private static final int SIMULATION_INTERVAL_TICKS = 2;
	private static final int SNAPSHOT_INTERVAL_TICKS = 5;
	private static final int SAVE_INTERVAL_TICKS = 20;
	/**
	 * Maximale Entfernung (Blöcke) für periodische Snapshots. Spieler weiter weg bekommen
	 * nur beim Betreten der Welt den Initial-Snapshot und History (M5).
	 */
	public static final double SYNC_RANGE_BLOCKS = 128.0;
	private static final double SYNC_RANGE_SQ = SYNC_RANGE_BLOCKS * SYNC_RANGE_BLOCKS;

	private static PlantManager instance;

	private final MinecraftServer server;
	private final PlantSavedData data;
	private SimulationEngine engine;
	private final Set<Long> formedControllers = new HashSet<>();
	private long sequence;
	private int tickCounter;

	private PlantManager(MinecraftServer server) {
		this.server = server;
		this.data = server.getDataStorage().computeIfAbsent(PlantSavedData.TYPE);
		SimulationParameters params = SimulationParameters.defaults();
		SimulationEngine loaded = null;
		if (data.engineData.length > 0) {
			try {
				loaded = SimulationEngine.load(params, data.engineData);
			} catch (IOException | RuntimeException e) {
				Atomkraftwerke.LOGGER.error("Anlagenzustand konnte nicht geladen werden, starte im Nennbetrieb", e);
			}
		}
		this.engine = loaded != null ? loaded : new SimulationEngine(params, PlantState.nominal(params));
		this.engine.setLogger(Atomkraftwerke.LOGGER::warn);
		this.formedControllers.addAll(data.controllers);
		this.engine.setRpvFormed(!formedControllers.isEmpty());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> instance = new PlantManager(server));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (instance != null) {
				instance.writeData();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> instance = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (instance != null && instance.server == server) {
				instance.tick();
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (instance != null) {
				instance.sendInitial(handler.getPlayer());
			}
		});
	}

	public static PlantManager get(MinecraftServer server) {
		if (instance == null || instance.server != server) {
			instance = new PlantManager(server);
		}
		return instance;
	}

	public SimulationEngine engine() {
		return engine;
	}

	public void submit(ControlCommand command) {
		engine.submit(command);
	}

	/** Meldung eines RDB-Controllers über seinen Multiblock-Zustand. */
	public void reportReactorVessel(BlockPos controller, boolean formed) {
		boolean changed = formed ? formedControllers.add(controller.asLong()) : formedControllers.remove(controller.asLong());
		if (changed) {
			engine.setRpvFormed(!formedControllers.isEmpty());
			writeData();
		}
	}

	private void tick() {
		tickCounter++;
		if (tickCounter % SIMULATION_INTERVAL_TICKS == 0) {
			engine.tick(SIMULATION_INTERVAL_TICKS / 20.0);
		}
		List<AlarmInstance> events = engine.alarms().drainEvents();
		if (!events.isEmpty() || tickCounter % SNAPSHOT_INTERVAL_TICKS == 0) {
			// Alarmereignisse werden sofort mit einem vollständigen Snapshot übertragen.
			broadcastSnapshot();
		}
		if (tickCounter % SAVE_INTERVAL_TICKS == 0) {
			writeData();
		}
	}

	private void writeData() {
		data.engineData = engine.save();
		data.rpvFormed = engine.rpvFormed();
		data.controllers = new ArrayList<>(formedControllers);
		data.setDirty();
	}

	public PlantSnapshot snapshot() {
		return engine.snapshot(PLANT_ID, ++sequence);
	}

	/**
	 * Periodische Snapshots nur an Spieler in Reichweite der Anlage (M5).
	 * Ohne registrierte Controller (noch keine Anlage) wird an alle gesendet,
	 * damit der Demo-Bau und Tests nicht „stumm“ bleiben.
	 */
	private void broadcastSnapshot() {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			return;
		}
		PlantSnapshotPayload payload = new PlantSnapshotPayload(snapshot());
		boolean hasPlant = !formedControllers.isEmpty();
		for (ServerPlayer player : players) {
			if (!hasPlant || isInSyncRange(player)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	private boolean isInSyncRange(ServerPlayer player) {
		double px = player.getX();
		double py = player.getY();
		double pz = player.getZ();
		for (long packed : formedControllers) {
			BlockPos pos = BlockPos.of(packed);
			double dx = px - (pos.getX() + 0.5);
			double dy = py - (pos.getY() + 0.5);
			double dz = pz - (pos.getZ() + 0.5);
			if (dx * dx + dy * dy + dz * dz <= SYNC_RANGE_SQ) {
				return true;
			}
		}
		return false;
	}

	private void sendInitial(ServerPlayer player) {
		ServerPlayNetworking.send(player, new PlantSnapshotPayload(snapshot()));
		ServerPlayNetworking.send(player, PlantHistoryPayload.of(PLANT_ID, engine));
	}

	/** Sendet allen Spielern den aktuellen Verlauf, z. B. nach einem Szenario-Reset. */
	public void broadcastHistory() {
		PlantHistoryPayload payload = PlantHistoryPayload.of(PLANT_ID, engine);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
