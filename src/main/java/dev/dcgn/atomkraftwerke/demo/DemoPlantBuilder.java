package dev.dcgn.atomkraftwerke.demo;

import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.MachineBlock;
import dev.dcgn.atomkraftwerke.blocks.MonitorBlock;
import dev.dcgn.atomkraftwerke.blocks.PipeBlock;
import dev.dcgn.atomkraftwerke.blocks.ReactorControllerBlock;
import dev.dcgn.atomkraftwerke.monitors.ScreenType;
import dev.dcgn.atomkraftwerke.multiblock.ReactorVesselStructure;
import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Baut eine Demonstrationsanlage für Unterricht, Video und Screenshots: Leitwarte mit Monitorwänden
 * und Bedienpulten, Reaktorgebäude mit Reaktordruckbehälter und Primärkreislauf, Maschinenhaus und Kühlturm.
 * Die Anlage wird nördlich (negative z-Richtung) des Ursprungs gebaut. Alle Maße sind in Blöcken.
 */
public final class DemoPlantBuilder {
	/** Positionen, die Tests und Screenshots als Kamerastandorte nutzen (relativ zum Ursprung). */
	public static final BlockPos CONTROL_ROOM_VIEW = new BlockPos(0, 0, -4);
	public static final BlockPos REACTOR_CENTER = new BlockPos(-15, 0, -34);
	public static final BlockPos TURBINE_HALL_CENTER = new BlockPos(22, 0, -32);
	public static final BlockPos COOLING_TOWER_CENTER = new BlockPos(50, 0, -34);

	private final ServerLevel level;
	private final BlockPos origin;

	private DemoPlantBuilder(ServerLevel level, BlockPos origin) {
		this.level = level;
		this.origin = origin;
	}

	public static void build(ServerLevel level, BlockPos origin, Direction unused) {
		DemoPlantBuilder b = new DemoPlantBuilder(level, origin);
		b.ground();
		b.controlRoom();
		b.reactorBuilding();
		b.turbineHall();
		b.coolingTower();
		b.connectingPipes();
	}

	// --- Hilfsfunktionen ---------------------------------------------------------------------

	private BlockPos at(int x, int y, int z) {
		return origin.offset(x, y, z);
	}

	private void set(int x, int y, int z, BlockState state) {
		level.setBlock(at(x, y, z), state, Block.UPDATE_CLIENTS);
	}

	private void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					set(x, y, z, state);
				}
			}
		}
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		fill(x1, y1, z1, x2, y2, z2, block.defaultBlockState());
	}

	/** Quader mit Wänden, Boden und Decke, innen leer. */
	private void hollowBox(int x1, int y1, int z1, int x2, int y2, int z2, Block wall, Block floor, Block roof) {
		fill(x1, y1, z1, x2, y2, z2, Blocks.AIR);
		fill(x1, y1, z1, x2, y1, z2, floor);
		fill(x1, y2, z1, x2, y2, z2, roof);
		fill(x1, y1, z1, x1, y2, z2, wall);
		fill(x2, y1, z1, x2, y2, z2, wall);
		fill(x1, y1, z1, x2, y2, z1, wall);
		fill(x1, y1, z2, x2, y2, z2, wall);
	}

	private BlockState facing(Block block, Direction dir) {
		return block.defaultBlockState().setValue(MachineBlock.FACING, dir);
	}

	private BlockState pipe(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(PipeBlock.AXIS, axis);
	}

	private void monitorWall(int x1, int y1, int z, int width, int height, Direction facing, ScreenType type) {
		Direction right = facing.getCounterClockWise();
		for (int dx = 0; dx < width; dx++) {
			for (int dy = 0; dy < height; dy++) {
				BlockPos pos = at(x1, y1 + dy, z).relative(right, dx);
				level.setBlock(pos, ModBlocks.MONITOR.defaultBlockState().setValue(MonitorBlock.FACING, facing), Block.UPDATE_CLIENTS);
				if (level.getBlockEntity(pos) instanceof MonitorBlockEntity be) {
					be.setScreenType(type);
				}
			}
		}
	}

	// --- Bauabschnitte ----------------------------------------------------------------------

	private void ground() {
		// Freiräumen und befestigte Fläche
		fill(-30, 0, -50, 64, 3, 6, Blocks.AIR);
		fill(-30, -1, -50, 64, -1, 6, Blocks.STONE_BRICKS);
		fill(-2, -1, -1, 2, -1, 6, Blocks.POLISHED_ANDESITE);
	}

	private void controlRoom() {
		// Gebäude: innen x -8..8, z -13..-3, Höhe 6
		hollowBox(-9, -1, -14, 9, 6, -2, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
		// Fensterband und Tür in der Südwand
		fill(-8, 1, -2, 8, 3, -2, Blocks.GLASS);
		fill(-1, 0, -2, 1, 2, -2, Blocks.AIR);
		// Deckenbeleuchtung
		for (int x = -7; x <= 7; x += 3) {
			for (int z = -12; z <= -4; z += 3) {
				set(x, 6, z, Blocks.SEA_LANTERN);
			}
		}
		// Bodenbelag
		fill(-8, -1, -13, 8, -1, -3, Blocks.POLISHED_ANDESITE);
		fill(-8, -1, -9, 8, -1, -9, Blocks.GRAY_CONCRETE);

		// Monitorwände an der Nordwand (schauen nach Süden)
		monitorWall(-2, 1, -13, 4, 3, Direction.SOUTH, ScreenType.REACTOR_OVERVIEW);
		monitorWall(-7, 1, -13, 3, 2, Direction.SOUTH, ScreenType.PRIMARY_LOOP);
		monitorWall(-7, 3, -13, 3, 2, Direction.SOUTH, ScreenType.REACTOR_CORE);
		monitorWall(4, 1, -13, 3, 2, Direction.SOUTH, ScreenType.POWER_GENERATION);
		monitorWall(4, 3, -13, 3, 2, Direction.SOUTH, ScreenType.ALARMS);
		// Seitenwände
		monitorWall(-8, 1, -6, 3, 2, Direction.EAST, ScreenType.SECONDARY_LOOP);
		monitorWall(8, 1, -10, 3, 2, Direction.WEST, ScreenType.TURBINE_GENERATOR);

		// Bedienpulte (M4: Steuerstäbe, SCRAM, Quittierung, Pumpen)
		for (int x = -5; x <= 5; x++) {
			if (x == 0) {
				continue;
			}
			set(x, 0, -9, facing(ModBlocks.CONTROL_DESK, Direction.SOUTH));
		}
		// Schichtleiterpult mit kleinem Monitor
		set(0, 0, -6, facing(ModBlocks.CONTROL_DESK, Direction.SOUTH));
		monitorWall(0, 1, -6, 1, 1, Direction.SOUTH, ScreenType.ALARMS);
	}

	private void reactorBuilding() {
		int cx = REACTOR_CENTER.getX();
		int cz = REACTOR_CENTER.getZ();
		int radius = 11;
		int wallHeight = 14;
		// Boden
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double d = Math.sqrt(x * x + z * z);
				if (d <= radius + 0.5) {
					set(cx + x, -1, cz + z, Blocks.SMOOTH_STONE);
					for (int y = 0; y <= wallHeight + radius; y++) {
						set(cx + x, y, cz + z, Blocks.AIR);
					}
				}
			}
		}
		// Sicherheitsbehälter: Zylinder mit Kuppel, Fensterband zur Leitwarte hin
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double d = Math.sqrt(x * x + z * z);
				if (d > radius - 0.5 && d <= radius + 0.5) {
					for (int y = 0; y < wallHeight; y++) {
						boolean window = y >= 3 && y <= 5 && z > 0;
						set(cx + x, y, cz + z, window ? Blocks.GLASS : Blocks.WHITE_CONCRETE);
					}
				}
			}
		}
		// Kuppel: jede Säule wird bis zur niedrigsten Nachbarhöhe aufgefüllt, damit keine Lücken entstehen.
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				int top = domeTop(radius, x, z);
				if (top < 0) {
					continue;
				}
				int lowest = Math.min(Math.min(domeTop(radius, x + 1, z), domeTop(radius, x - 1, z)),
						Math.min(domeTop(radius, x, z + 1), domeTop(radius, x, z - 1)));
				int from = Math.max(0, Math.min(top, lowest + 1));
				for (int y = from; y <= top; y++) {
					set(cx + x, wallHeight + y, cz + z, Blocks.WHITE_CONCRETE);
				}
			}
		}
		// Innenbeleuchtung
		for (int a = 0; a < 360; a += 30) {
			int x = (int) Math.round(Math.cos(Math.toRadians(a)) * (radius - 1));
			int z = (int) Math.round(Math.sin(Math.toRadians(a)) * (radius - 1));
			set(cx + x, 9, cz + z, Blocks.SEA_LANTERN);
		}
		fill(cx - 2, wallHeight + 6, cz - 2, cx + 2, wallHeight + 6, cz + 2, Blocks.SEA_LANTERN);
		// Betonsockel für den Reaktordruckbehälter
		fill(cx - 2, -1, cz - 2, cx + 2, -1, cz + 2, Blocks.GRAY_CONCRETE);

		// Reaktordruckbehälter (Controller schaut nach Süden zur Leitwarte)
		BlockPos controller = at(cx, 1, cz + 1);
		level.setBlock(controller, ModBlocks.REACTOR_CONTROLLER.defaultBlockState()
				.setValue(ReactorControllerBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		ReactorVesselStructure.build(level, controller, Direction.SOUTH);

		// Dampferzeuger (5 hoch) links und rechts, Druckhalter (4 hoch) hinten
		for (int y = 0; y < 5; y++) {
			set(cx - 6, y, cz, ModBlocks.STEAM_GENERATOR);
			set(cx + 6, y, cz, ModBlocks.STEAM_GENERATOR);
		}
		for (int y = 0; y < 4; y++) {
			set(cx, y, cz - 5, ModBlocks.PRESSURIZER);
		}
		// Hauptkühlmittelpumpen
		set(cx - 6, 0, cz + 4, facing(ModBlocks.COOLANT_PUMP, Direction.SOUTH));
		set(cx + 6, 0, cz + 4, facing(ModBlocks.COOLANT_PUMP, Direction.SOUTH));
		set(cx - 6, 0, cz - 4, facing(ModBlocks.COOLANT_PUMP, Direction.NORTH));
		set(cx + 6, 0, cz - 4, facing(ModBlocks.COOLANT_PUMP, Direction.NORTH));

		// Heiße Stränge: RDB -> Dampferzeuger (oben)
		for (int x = 2; x <= 5; x++) {
			set(cx - x, 2, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
			set(cx + x, 2, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
		}
		// Kalte Stränge: Dampferzeuger -> Pumpen -> RDB (unten)
		for (int z = 1; z <= 3; z++) {
			set(cx - 6, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 6, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx - 6, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 6, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
		}
		for (int x = 2; x <= 5; x++) {
			set(cx - x, 0, cz + 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(cx + x, 0, cz + 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(cx - x, 0, cz - 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(cx + x, 0, cz - 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
		}
		for (int z = 2; z <= 4; z++) {
			set(cx - 1, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 1, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx - 1, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 1, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
		}
		// Druckhalter-Anschlussleitung
		for (int z = 2; z <= 4; z++) {
			set(cx, 2, cz - z, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.Z));
		}
		// Frischdampfleitungen aus den Dampferzeugern nach oben
		for (int y = 5; y <= 7; y++) {
			set(cx - 6, y, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.Y));
			set(cx + 6, y, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.Y));
		}
		for (int x = -5; x <= 5; x++) {
			set(cx + x, 7, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
		}
		// Rundlaufkran als Stahlträger
		for (int x = -radius + 1; x <= radius - 1; x++) {
			set(cx + x, 11, cz - 2, Blocks.IRON_BLOCK);
			set(cx + x, 11, cz + 2, Blocks.IRON_BLOCK);
		}
		fill(cx - 1, 11, cz - 1, cx + 1, 11, cz + 1, Blocks.YELLOW_CONCRETE);
	}

	/** Höhe der Kuppel über der Wandkrone an (x, z), oder -1 außerhalb. */
	private static int domeTop(int radius, int x, int z) {
		double h = radius * radius - x * x - z * z;
		if (h < 0) {
			return -1;
		}
		return (int) Math.round(Math.sqrt(h) * 0.8);
	}

	private void turbineHall() {
		int x1 = 10;
		int x2 = 36;
		int z1 = -42;
		int z2 = -22;
		hollowBox(x1, -1, z1, x2, 11, z2, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE, Blocks.GRAY_CONCRETE);
		// Oberlichtband und Fenster
		fill(x1 + 2, 11, -33, x2 - 2, 11, -31, Blocks.GLASS);
		fill(x1 + 1, 5, z2, x2 - 1, 8, z2, Blocks.GLASS);
		for (int x = x1 + 3; x < x2; x += 4) {
			set(x, 10, -27, Blocks.SEA_LANTERN);
			set(x, 10, -37, Blocks.SEA_LANTERN);
		}
		// Turbinentisch: Kondensatoren unten, Turbinen und Generator darauf
		int z = -32;
		for (int x = 14; x <= 29; x++) {
			set(x, 0, z, ModBlocks.CONDENSER);
			set(x, 0, z - 1, ModBlocks.CONDENSER);
			set(x, 0, z + 1, ModBlocks.CONDENSER);
		}
		for (int x = 14; x <= 25; x++) {
			set(x, 1, z, facing(ModBlocks.TURBINE, Direction.SOUTH));
			set(x, 1, z - 1, facing(ModBlocks.TURBINE, Direction.NORTH));
			set(x, 1, z + 1, facing(ModBlocks.TURBINE, Direction.SOUTH));
			if (x % 4 != 1) {
				set(x, 2, z, facing(ModBlocks.TURBINE, Direction.SOUTH));
			}
		}
		for (int x = 26; x <= 29; x++) {
			for (int dz = -1; dz <= 1; dz++) {
				set(x, 1, z + dz, facing(ModBlocks.GENERATOR, dz < 0 ? Direction.NORTH : Direction.SOUTH));
				set(x, 2, z + dz, facing(ModBlocks.GENERATOR, dz < 0 ? Direction.NORTH : Direction.SOUTH));
			}
		}
		// Kühlwasserpumpen und Leitungen
		for (int x = 15; x <= 27; x += 4) {
			set(x, 0, -25, facing(ModBlocks.COOLING_WATER_PUMP, Direction.SOUTH));
			for (int dz = -30; dz <= -26; dz++) {
				set(x, 0, dz, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			}
		}
		// Kranbahn
		for (int x = x1 + 1; x < x2; x++) {
			set(x, 9, z1 + 1, Blocks.IRON_BLOCK);
			set(x, 9, z2 - 1, Blocks.IRON_BLOCK);
		}
		fill(20, 9, z1 + 1, 21, 9, z2 - 1, Blocks.YELLOW_CONCRETE);
		// Tor zur Leitwarte hin
		fill(20, 0, z2, 24, 4, z2, Blocks.AIR);
	}

	private void coolingTower() {
		int cx = COOLING_TOWER_CENTER.getX();
		int cz = COOLING_TOWER_CENTER.getZ();
		int height = 34;
		double throatRadius = 7.0;
		double throatHeight = 24.0;
		double baseRadius = 12.0;
		double c = throatHeight / Math.sqrt((baseRadius / throatRadius) * (baseRadius / throatRadius) - 1);
		int max = (int) Math.ceil(baseRadius) + 1;
		// Becken
		for (int x = -max; x <= max; x++) {
			for (int z = -max; z <= max; z++) {
				double d = Math.sqrt(x * x + z * z);
				if (d <= baseRadius + 0.5) {
					set(cx + x, -1, cz + z, d < baseRadius - 1 ? Blocks.WATER : Blocks.SMOOTH_STONE);
					for (int y = 0; y <= height + 2; y++) {
						set(cx + x, y, cz + z, Blocks.AIR);
					}
				}
			}
		}
		// Hyperboloid-Schale; unten Stützen mit Lufteinlass
		for (int y = 0; y <= height; y++) {
			double dy = (y - throatHeight) / c;
			double r = throatRadius * Math.sqrt(1 + dy * dy);
			double dyNext = (y + 1 - throatHeight) / c;
			double rNext = throatRadius * Math.sqrt(1 + dyNext * dyNext);
			// Die Schale muss so dick sein, dass sich benachbarte Ebenen überlappen.
			double tolerance = Math.max(0.6, Math.abs(rNext - r) / 2 + 0.55);
			for (int x = -max; x <= max; x++) {
				for (int z = -max; z <= max; z++) {
					double d = Math.sqrt(x * x + z * z);
					if (Math.abs(d - r) <= tolerance) {
						boolean inlet = y <= 2 && (Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z, x))), 30) >= 8);
						if (!inlet) {
							boolean band = y == height || y == height - 1;
							set(cx + x, y, cz + z, band ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
						}
					}
				}
			}
		}
		// Rauch von Signalfeuern als Andeutung der Dampfschwaden
		BlockState fire = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true);
		int[][] spots = {{0, 0}, {3, 2}, {-3, 2}, {2, -3}, {-2, -3}};
		for (int[] s : spots) {
			set(cx + s[0], -1, cz + s[1], Blocks.HAY_BLOCK);
			set(cx + s[0], 0, cz + s[1], fire);
		}
	}

	private void connectingPipes() {
		// Frischdampf vom Reaktorgebäude ins Maschinenhaus (oberirdisch auf Stützen)
		int y = 7;
		int z = -34;
		for (int x = REACTOR_CENTER.getX() + 11; x <= 10; x++) {
			set(x, y, z, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
			if (x % 4 == 0 && x > REACTOR_CENTER.getX() + 11) {
				for (int py = 0; py < y; py++) {
					set(x, py, z, Blocks.IRON_BARS);
				}
			}
		}
		// Kühlwasser zum Kühlturm
		for (int x = 36; x <= COOLING_TOWER_CENTER.getX() - 12; x++) {
			set(x, 0, -26, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(x, 0, -38, pipe(ModBlocks.PIPE, Direction.Axis.X));
		}
		// Weg zwischen Leitwarte und Maschinenhaus
		fill(9, -1, -8, 24, -1, -6, Blocks.POLISHED_ANDESITE);
		fill(22, -1, -21, 24, -1, -6, Blocks.POLISHED_ANDESITE);
	}
}
