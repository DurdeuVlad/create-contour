package net.createcontour.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Directional layer plate: FACING is the face the slice hugs (the
 * clicked face's opposite), LAYERS 1..8 at 2px per layer measured inward
 * from that face. Covers what `contour_layers` cannot: vertical wall
 * slices and ceiling plates. Placement, growth, prices and the wrench
 * follow {@link ContourStackBlock}.
 */
public class ContourSliceBlock extends ContourStackBlock {

	public static final EnumProperty<Direction> FACING =
		BlockStateProperties.FACING;
	public static final IntegerProperty LAYERS =
		IntegerProperty.create("layers", 1, 8);

	public ContourSliceBlock(Properties pProperties) {
		super(pProperties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false)
			.setValue(FACING, Direction.DOWN).setValue(LAYERS, 1));
	}

	@Override
	public IntegerProperty sizeProperty() {
		return LAYERS;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING).add(LAYERS));
	}

	/** Pixel-space boxes for collision AND render (single source). */
	public static List<float[]> boxesFor(BlockState state) {
		int t = state.getValue(LAYERS) * 2;
		return List.of(switch (state.getValue(FACING)) {
			case DOWN -> new float[]{0, 0, 0, 16, t, 16};
			case UP -> new float[]{0, 16 - t, 0, 16, 16, 16};
			case NORTH -> new float[]{0, 0, 0, 16, 16, t};
			case SOUTH -> new float[]{0, 0, 16 - t, 16, 16, 16};
			case WEST -> new float[]{0, 0, 0, t, 16, 16};
			default -> new float[]{16 - t, 0, 0, 16, 16, 16};
		});
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return cachedShape(state, ContourSliceBlock::boxesFor);
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return state.getValue(LAYERS) < 8;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState grown = grown(ctx);
		return grown != null ? grown : withWater(defaultBlockState()
			.setValue(FACING, ctx.getClickedFace().getOpposite()), ctx);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return rotate(state, mirror.getRotation(state.getValue(FACING)));
	}
}
