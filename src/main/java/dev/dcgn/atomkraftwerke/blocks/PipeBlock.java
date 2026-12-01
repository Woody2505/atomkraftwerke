package dev.dcgn.atomkraftwerke.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dekorative Rohrleitung ohne eigene Strömungssimulation (siehe docs/project.md, Abschnitt 5.5). */
public class PipeBlock extends RotatedPillarBlock {
	public static final MapCodec<PipeBlock> CODEC = simpleCodec(PipeBlock::new);
	private static final VoxelShape SHAPE_Y = box(3, 0, 3, 13, 16, 13);
	private static final VoxelShape SHAPE_X = box(0, 3, 3, 16, 13, 13);
	private static final VoxelShape SHAPE_Z = box(3, 3, 0, 13, 13, 16);

	public PipeBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public MapCodec<? extends RotatedPillarBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Direction.Axis axis = state.getValue(AXIS);
		return switch (axis) {
			case X -> SHAPE_X;
			case Y -> SHAPE_Y;
			case Z -> SHAPE_Z;
		};
	}
}
