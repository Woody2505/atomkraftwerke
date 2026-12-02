package dev.dcgn.atomkraftwerke.networking;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Bedienhandlung vom Client an den Server (M4, docs/project.md Abschnitt 9.3).
 * Der Server validiert und stellt den Befehl in die Simulationswarteschlange.
 */
public record ControlActionPayload(BlockPos pos, byte action, int index, float value) implements CustomPacketPayload {
	public static final Type<ControlActionPayload> TYPE = new Type<>(Atomkraftwerke.id("control_action"));

	/** Aktionen, die von Konsolen ausgelöst werden können. */
	public static final byte ROD_INSERT = 0;
	public static final byte ROD_WITHDRAW = 1;
	public static final byte SCRAM_TRIGGER = 2;
	public static final byte SCRAM_RESET = 3;
	public static final byte ALARM_ACK_ALL = 4;
	public static final byte PRIMARY_PUMP_START = 5;
	public static final byte PRIMARY_PUMP_STOP = 6;
	public static final byte COOLING_PUMP_START = 7;
	public static final byte COOLING_PUMP_STOP = 8;

	public static final StreamCodec<FriendlyByteBuf, ControlActionPayload> CODEC = StreamCodec.of(
			ControlActionPayload::write, ControlActionPayload::read);

	private static void write(FriendlyByteBuf buf, ControlActionPayload p) {
		buf.writeBlockPos(p.pos);
		buf.writeByte(p.action);
		buf.writeVarInt(p.index);
		buf.writeFloat(p.value);
	}

	private static ControlActionPayload read(FriendlyByteBuf buf) {
		return new ControlActionPayload(buf.readBlockPos(), buf.readByte(), buf.readVarInt(), buf.readFloat());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Registriert den Server-Handler. */
	public static void registerHandler() {
		ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			Level level = player.level();
			if (!level.isClientSide()) {
				handle(player, payload);
			}
		});
	}

	private static void handle(ServerPlayer player, ControlActionPayload payload) {
		BlockPos pos = payload.pos;
		// Entfernung: Interaktionsreichweite (ca. 6 Blöcke)
		if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 36.0) {
			return;
		}
		var state = player.level().getBlockState(pos);
		if (!(state.getBlock() instanceof dev.dcgn.atomkraftwerke.blocks.ControlDeskBlock)) {
			return;
		}

		ControlCommand command = toCommand(payload);
		if (command == null) {
			return;
		}
		PlantManager.get(player.server).submit(command);
	}

	private static ControlCommand toCommand(ControlActionPayload p) {
		return switch (p.action) {
			case ROD_INSERT -> ControlCommand.of(CommandType.ROD_INSERT_STEP);
			case ROD_WITHDRAW -> ControlCommand.of(CommandType.ROD_WITHDRAW_STEP);
			case SCRAM_TRIGGER -> ControlCommand.of(CommandType.SCRAM_TRIGGER);
			case SCRAM_RESET -> ControlCommand.of(CommandType.SCRAM_RESET);
			case ALARM_ACK_ALL -> ControlCommand.of(CommandType.ALARM_ACKNOWLEDGE_ALL);
			case PRIMARY_PUMP_START -> {
				int idx = Math.max(0, Math.min(3, p.index));
				yield ControlCommand.of(CommandType.PRIMARY_PUMP_START, idx);
			}
			case PRIMARY_PUMP_STOP -> {
				int idx = Math.max(0, Math.min(3, p.index));
				yield ControlCommand.of(CommandType.PRIMARY_PUMP_STOP, idx);
			}
			case COOLING_PUMP_START -> ControlCommand.of(CommandType.COOLING_PUMP_START);
			case COOLING_PUMP_STOP -> ControlCommand.of(CommandType.COOLING_PUMP_STOP);
			default -> null;
		};
	}
}
