package dev.dcgn.atomkraftwerke.simulation.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * Persistenter Weltspeicher der Anlage (Variante A aus docs/project.md, Abschnitt 12.2).
 * Der Simulationszustand liegt als versioniertes Byte-Format vor, das der Simulationskern selbst schreibt.
 */
public final class PlantSavedData extends SavedData {
	public static final Codec<PlantSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BYTE_BUFFER.optionalFieldOf("engine", ByteBuffer.allocate(0)).forGetter(d -> ByteBuffer.wrap(d.engineData)),
			Codec.BOOL.optionalFieldOf("rpv_formed", false).forGetter(d -> d.rpvFormed),
			Codec.LONG.listOf().optionalFieldOf("controllers", List.of()).forGetter(d -> d.controllers)
	).apply(i, PlantSavedData::new));

	/**
	 * Der Datentyp „Befehlsspeicher“ wird nur für die Versionskennung genutzt; seine Datenkorrekturen
	 * berühren die eigenen Felder nicht.
	 */
	public static final SavedDataType<PlantSavedData> TYPE = new SavedDataType<>(
			Atomkraftwerke.id("plant"), PlantSavedData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	byte[] engineData;
	boolean rpvFormed;
	List<Long> controllers;

	public PlantSavedData() {
		this(ByteBuffer.allocate(0), false, List.of());
	}

	private PlantSavedData(ByteBuffer engine, boolean rpvFormed, List<Long> controllers) {
		byte[] bytes = new byte[engine.remaining()];
		engine.duplicate().get(bytes);
		this.engineData = bytes;
		this.rpvFormed = rpvFormed;
		this.controllers = List.copyOf(controllers);
	}
}
