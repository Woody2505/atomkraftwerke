package dev.dcgn.atomkraftwerke.blocks;

import com.mojang.serialization.MapCodec;
import dev.dcgn.atomkraftwerke.networking.ControlActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bedienpult der Leitwarte (M4).
 * Trefferzonen auf der Oberseite steuern Steuerstäbe, Notabschaltung, Quittierung und Pumpen.
 * Siehe docs/project.md Abschnitt 9.
 */
public class ControlDeskBlock extends HorizontalDirectionalBlock {
	public static final MapCodec<ControlDeskBlock> CODEC = simpleCodec(ControlDeskBlock::new);

	public ControlDeskBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			byte action = resolveAction(state, hit, player.isShiftKeyDown());
			if (action >= 0) {
				ClientPlayNetworking.send(new ControlActionPayload(pos, action, 0, 0f));
				player.displayClientMessage(Component.literal(actionLabel(action)), true);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.CONSUME;
	}

	/**
	 * Ermittelt die Aktion aus der Trefferposition auf der Oberseite.
	 * Lokale Koordinaten relativ zur Blickrichtung des Blocks (0–1).
	 *
	 * Layout (von vorne gesehen, Oberseite):
	 *  links   mitte   rechts
	 *  [Stäbe] [Quitt] [SCRAM]
	 *  [Pumpe] [Pumpe] [Kühl ]
	 */
	private static byte resolveAction(BlockState state, BlockHitResult hit, boolean sneaking) {
		if (hit.getDirection() != Direction.UP) {
			// Seitenklick: grobe Aktionen
			if (sneaking) {
				return ControlActionPayload.ALARM_ACK_ALL;
			}
			return ControlActionPayload.ROD_INSERT;
		}

		Direction facing = state.getValue(FACING);
		Vec3 loc = hit.getLocation().subtract(Vec3.atLowerCornerOf(hit.getBlockPos()));

		// Lokale x/z relativ zur Front des Blocks (0 = links/vorne, 1 = rechts/hinten)
		double localX;
		double localZ;
		switch (facing) {
			case NORTH -> { localX = 1.0 - loc.x; localZ = loc.z; }
			case SOUTH -> { localX = loc.x; localZ = 1.0 - loc.z; }
			case WEST  -> { localX = loc.z; localZ = loc.x; }
			case EAST  -> { localX = 1.0 - loc.z; localZ = 1.0 - loc.x; }
			default -> { localX = loc.x; localZ = loc.z; }
		}

		boolean front = localZ < 0.5;
		if (front) {
			if (localX < 0.33) {
				return sneaking ? ControlActionPayload.ROD_WITHDRAW : ControlActionPayload.ROD_INSERT;
			}
			if (localX < 0.66) {
				return ControlActionPayload.ALARM_ACK_ALL;
			}
			return sneaking ? ControlActionPayload.SCRAM_RESET : ControlActionPayload.SCRAM_TRIGGER;
		} else {
			if (localX < 0.33) {
				return sneaking ? ControlActionPayload.PRIMARY_PUMP_STOP : ControlActionPayload.PRIMARY_PUMP_START;
			}
			if (localX < 0.66) {
				return sneaking ? ControlActionPayload.PRIMARY_PUMP_STOP : ControlActionPayload.PRIMARY_PUMP_START;
			}
			return sneaking ? ControlActionPayload.COOLING_PUMP_STOP : ControlActionPayload.COOLING_PUMP_START;
		}
	}

	private static String actionLabel(byte action) {
		return switch (action) {
			case ControlActionPayload.ROD_INSERT -> "Steuerstäbe: Einfahren";
			case ControlActionPayload.ROD_WITHDRAW -> "Steuerstäbe: Ausfahren";
			case ControlActionPayload.SCRAM_TRIGGER -> "Notabschaltung!";
			case ControlActionPayload.SCRAM_RESET -> "Notabschaltung zurücksetzen";
			case ControlActionPayload.ALARM_ACK_ALL -> "Alarme quittiert";
			case ControlActionPayload.PRIMARY_PUMP_START -> "Hauptkühlmittelpumpe Start";
			case ControlActionPayload.PRIMARY_PUMP_STOP -> "Hauptkühlmittelpumpe Stopp";
			case ControlActionPayload.COOLING_PUMP_START -> "Kühlwasserpumpe Start";
			case ControlActionPayload.COOLING_PUMP_STOP -> "Kühlwasserpumpe Stopp";
			default -> "Aktion";
		};
	}
}
