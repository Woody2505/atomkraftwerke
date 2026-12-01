package dev.dcgn.atomkraftwerke.networking;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.alarms.AlarmState;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.OperatingMode;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Periodischer Anlagen-Snapshot vom Server an die Clients (siehe docs/project.md, Abschnitt 12.4).
 * Messwerte werden in fester Reihenfolge als float übertragen, ohne Feldnamen.
 */
public record PlantSnapshotPayload(PlantSnapshot snapshot) implements CustomPacketPayload {
	public static final Type<PlantSnapshotPayload> TYPE = new Type<>(Atomkraftwerke.id("snapshot"));
	public static final int MAX_ALARMS = 32;
	public static final StreamCodec<FriendlyByteBuf, PlantSnapshotPayload> CODEC = StreamCodec.of(
			PlantSnapshotPayload::write, PlantSnapshotPayload::read);

	private static void write(FriendlyByteBuf buf, PlantSnapshotPayload payload) {
		PlantSnapshot s = payload.snapshot;
		buf.writeVarInt(s.plantId());
		buf.writeVarLong(s.sequence());
		buf.writeDouble(s.simulationTime());
		buf.writeFloat(s.timeScale());
		buf.writeByte(s.mode().ordinal());
		buf.writeByte(s.overallSeverity().ordinal());
		buf.writeVarInt(s.flags());
		buf.writeVarInt(s.values().length);
		for (float v : s.values()) {
			buf.writeFloat(v);
		}
		int count = Math.min(MAX_ALARMS, s.alarms().size());
		buf.writeVarInt(count);
		for (int i = 0; i < count; i++) {
			PlantSnapshot.AlarmEntry a = s.alarms().get(i);
			buf.writeByte(a.id().ordinal());
			buf.writeByte(a.state().ordinal());
			buf.writeFloat((float) a.raisedAt());
		}
	}

	private static PlantSnapshotPayload read(FriendlyByteBuf buf) {
		int plantId = buf.readVarInt();
		long sequence = buf.readVarLong();
		double time = buf.readDouble();
		float timeScale = buf.readFloat();
		OperatingMode mode = byOrdinal(OperatingMode.values(), buf.readByte());
		AlarmSeverity severity = byOrdinal(AlarmSeverity.values(), buf.readByte());
		int flags = buf.readVarInt();
		int n = buf.readVarInt();
		if (n != Measurement.COUNT) {
			throw new DecoderException("Unerwartete Anzahl Messwerte: " + n);
		}
		float[] values = new float[n];
		for (int i = 0; i < n; i++) {
			values[i] = buf.readFloat();
		}
		int count = buf.readVarInt();
		if (count < 0 || count > MAX_ALARMS) {
			throw new DecoderException("Ungültige Alarmanzahl: " + count);
		}
		List<PlantSnapshot.AlarmEntry> alarms = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			AlarmId id = byOrdinal(AlarmId.values(), buf.readByte());
			AlarmState state = byOrdinal(AlarmState.values(), buf.readByte());
			alarms.add(new PlantSnapshot.AlarmEntry(id, state, buf.readFloat()));
		}
		return new PlantSnapshotPayload(new PlantSnapshot(plantId, sequence, time, timeScale, mode, severity, flags, values,
				List.copyOf(alarms)));
	}

	static <E> E byOrdinal(E[] values, int ordinal) {
		if (ordinal < 0 || ordinal >= values.length) {
			throw new DecoderException("Ungültiger Wert: " + ordinal);
		}
		return values[ordinal];
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
