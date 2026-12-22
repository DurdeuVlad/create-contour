package net.createcontour.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Half layer: the fine-grained sibling of the 2px layer plate - LAYERS
 * 1..8 at 1px per layer, so a fully-stacked block reaches exactly half
 * a slab's height. Placement, growth, prices and the wrench follow
 * {@link ContourStackBlock}.
 */
public class ContourHalfLayerBlock extends ContourStackBlock {

	public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 8);

	private static final VoxelShape[] SHAPES = new VoxelShape[9];
	static {
		for (int i = 1; i <= 8; i++)
			SHAPES[i] = Block.box(0, 0, 0, 16, i, 16);
	}

	public ContourHalfLayerBlock(Properties pProperties) {
		super(pProperties);
		registerDefaultState(defaultBlockState()
			.setValue(WATERLOGGED, false).setValue(LAYERS, 1));
	}

	@Override
	public IntegerProperty sizeProperty() {
		return LAYERS;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LAYERS));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return SHAPES[state.getValue(LAYERS)];
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState grown = grown(ctx);
		return grown != null ? grown : withWater(defaultBlockState(), ctx);
	}
}
