package dev.dcgn.atomkraftwerke.networking;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.TrendHistory;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Verlaufsdaten für Trendkurven, gesendet beim Betreten der Welt. */
public record PlantHistoryPayload(int plantId, float[][] series) implements CustomPacketPayload {
	public static final Type<PlantHistoryPayload> TYPE = new Type<>(Atomkraftwerke.id("history"));
	public static final StreamCodec<FriendlyByteBuf, PlantHistoryPayload> CODEC = StreamCodec.of(
			PlantHistoryPayload::write, PlantHistoryPayload::read);

	public static PlantHistoryPayload of(int plantId, SimulationEngine engine) {
		Measurement[] ms = SimulationEngine.TREND_MEASUREMENTS;
		float[][] series = new float[ms.length][];
		for (int i = 0; i < ms.length; i++) {
			TrendHistory h = engine.trend(ms[i]);
			series[i] = h.toArray();
		}
		return new PlantHistoryPayload(plantId, series);
	}

	private static void write(FriendlyByteBuf buf, PlantHistoryPayload p) {
		buf.writeVarInt(p.plantId);
		buf.writeVarInt(p.series.length);
		for (float[] s : p.series) {
			buf.writeVarInt(s.length);
			for (float v : s) {
				buf.writeFloat(v);
			}
		}
	}

	private static PlantHistoryPayload read(FriendlyByteBuf buf) {
		int plantId = buf.readVarInt();
		int n = buf.readVarInt();
		if (n != SimulationEngine.TREND_MEASUREMENTS.length) {
			throw new DecoderException("Unerwartete Anzahl Verläufe: " + n);
		}
		float[][] series = new float[n][];
		for (int i = 0; i < n; i++) {
			int len = buf.readVarInt();
			if (len < 0 || len > SimulationEngine.TREND_CAPACITY) {
				throw new DecoderException("Ungültige Verlaufslänge: " + len);
			}
			series[i] = new float[len];
			for (int j = 0; j < len; j++) {
				series[i][j] = buf.readFloat();
			}
		}
		return new PlantHistoryPayload(plantId, series);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
