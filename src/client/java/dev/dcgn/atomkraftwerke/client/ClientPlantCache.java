package dev.dcgn.atomkraftwerke.client;

import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.TrendHistory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * Clientseitiger Datencache: aktueller und vorheriger Snapshot sowie Verlaufsdaten für Trendkurven
 * (siehe docs/project.md, Abschnitt 7.2). Renderer lesen nur von hier.
 */
public final class ClientPlantCache {
	private static @Nullable PlantSnapshot current;
	private static @Nullable PlantSnapshot previous;
	private static final TrendHistory[] TRENDS = new TrendHistory[SimulationEngine.TREND_MEASUREMENTS.length];
	private static double nextSampleTime = -1;
	private static long version;
	private static @Nullable AlarmSeverity lastHeardSeverity;

	static {
		for (int i = 0; i < TRENDS.length; i++) {
			TRENDS[i] = new TrendHistory(SimulationEngine.TREND_CAPACITY);
		}
	}

	private ClientPlantCache() {
	}

	public static void accept(PlantSnapshot snapshot) {
		if (current != null && snapshot.sequence() <= current.sequence() && snapshot.simulationTime() >= current.simulationTime()) {
			return;
		}
		if (current != null && snapshot.simulationTime() + 1e-6 < current.simulationTime()) {
			// Zeitsprung rückwärts (neue Welt): Verlauf verwerfen.
			clearTrends();
			lastHeardSeverity = null;
		}
		previous = current;
		current = snapshot;
		if (nextSampleTime < 0 || snapshot.simulationTime() >= nextSampleTime) {
			for (int i = 0; i < TRENDS.length; i++) {
				TRENDS[i].add(snapshot.get(SimulationEngine.TREND_MEASUREMENTS[i]));
			}
			nextSampleTime = Math.floor(snapshot.simulationTime()) + 1.0;
		}
		playSeverityCue(snapshot.overallSeverity());
		version++;
	}

	/**
	 * Kurzer Hinweis-Sound, wenn der Gesamtstatus auf CRITICAL oder SHUTDOWN springt (M6).
	 * Nutzt Vanilla-Sounds, damit keine eigenen Sound-Assets nötig sind.
	 */
	private static void playSeverityCue(AlarmSeverity severity) {
		if (severity == lastHeardSeverity) {
			return;
		}
		AlarmSeverity previous = lastHeardSeverity;
		lastHeardSeverity = severity;
		if (previous == null) {
			return; // kein Sound beim ersten Snapshot / Welt betreten
		}
		boolean escalate = (severity == AlarmSeverity.CRITICAL || severity == AlarmSeverity.SHUTDOWN)
				&& previous.ordinal() < severity.ordinal();
		if (!escalate) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		mc.getSoundManager().play(SimpleSoundInstance.forUI(
				severity == AlarmSeverity.SHUTDOWN ? SoundEvents.BELL_BLOCK : SoundEvents.NOTE_BLOCK_PLING,
				1.0f));
	}

	public static void acceptHistory(PlantHistoryPayload payload) {
		for (int i = 0; i < TRENDS.length && i < payload.series().length; i++) {
			TRENDS[i].clear();
			for (float v : payload.series()[i]) {
				TRENDS[i].add(v);
			}
		}
		version++;
	}

	private static void clearTrends() {
		for (TrendHistory t : TRENDS) {
			t.clear();
		}
		nextSampleTime = -1;
	}

	public static void clear() {
		current = null;
		previous = null;
		clearTrends();
		lastHeardSeverity = null;
		version++;
	}

	public static @Nullable PlantSnapshot current() {
		return current;
	}

	public static @Nullable PlantSnapshot previous() {
		return previous;
	}

	/** Zählt bei jeder Änderung hoch; Renderer bauen ihren Bildschirminhalt nur bei Änderungen neu auf. */
	public static long version() {
		return version;
	}

	public static @Nullable TrendHistory trend(Measurement m) {
		Measurement[] ms = SimulationEngine.TREND_MEASUREMENTS;
		for (int i = 0; i < ms.length; i++) {
			if (ms[i] == m) {
				return TRENDS[i];
			}
		}
		return null;
	}
}
