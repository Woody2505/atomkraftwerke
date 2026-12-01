package dev.dcgn.atomkraftwerke.multiblock;

import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Muster des Reaktordruckbehälters: 3 × 3 Blöcke Grundfläche, 4 Blöcke hoch.
 * Der Controller sitzt vorne in der Mitte der zweiten Ebene und schaut nach außen.
 *
 * <pre>
 * Ebene 0 (unten):  Hülle 3 × 3
 * Ebene 1 und 2:    Hülle ringsum, in der Mitte ein Brennelement (Controller ersetzt vorne ein Hüllenteil in Ebene 1)
 * Ebene 3 (oben):   Hülle ringsum, in der Mitte ein Steuerstabantrieb
 * </pre>
 */
public final class ReactorVesselStructure {
	public static final int WIDTH = 3;
	public static final int HEIGHT = 4;

	private ReactorVesselStructure() {
	}

	/** Mittelpunkt der Säule unten (Ebene 0) für einen Controller an dieser Position. */
	public static BlockPos bottomCenter(BlockPos controller, Direction facing) {
		return controller.relative(facing.getOpposite()).below();
	}

	/** Prüft das Muster. Gibt die Liste der fehlenden oder falschen Positionen zurück (leer = gültig). */
	public static List<BlockPos> check(Level level, BlockPos controller, Direction facing) {
		List<BlockPos> wrong = new ArrayList<>();
		BlockPos center = bottomCenter(controller, facing);
		for (int y = 0; y < HEIGHT; y++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos pos = center.offset(dx, y, dz);
					if (pos.equals(controller)) {
						continue;
					}
					if (!level.isLoaded(pos)) {
						return null;
					}
					Block expected = expectedAt(y, dx == 0 && dz == 0);
					if (!level.getBlockState(pos).is(expected)) {
						wrong.add(pos);
					}
				}
			}
		}
		return wrong;
	}

	private static Block expectedAt(int y, boolean centerColumn) {
		if (!centerColumn || y == 0) {
			return ModBlocks.REACTOR_VESSEL_CASING;
		}
		return y == HEIGHT - 1 ? ModBlocks.CONTROL_ROD_DRIVE : ModBlocks.FUEL_ASSEMBLY;
	}

	/** Baut die Struktur um einen bereits platzierten Controller (für Tests und Demonstration). */
	public static void build(Level level, BlockPos controller, Direction facing) {
		BlockPos center = bottomCenter(controller, facing);
		for (int y = 0; y < HEIGHT; y++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos pos = center.offset(dx, y, dz);
					if (!pos.equals(controller)) {
						level.setBlockAndUpdate(pos, expectedAt(y, dx == 0 && dz == 0).defaultBlockState());
					}
				}
			}
		}
	}
}
