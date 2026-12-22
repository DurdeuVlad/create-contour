package net.createcontour.block;

import java.util.ArrayList;
import java.util.List;
import net.createcontour.blockentity.ContourBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Openable gate matching the connective fence/wall family. FACING is
 * the direction the gate faces; its span runs perpendicular. IN_WALL
 * drops the bars 3px when both ends meet a connective neighbor
 * (vanilla in-wall rule). Click toggles; redstone holds open; the
 * wrench cycles facing. Same box list drives collision and render.
 */
public class ContourFenceGateBlock extends ContourBlock {

	public static final EnumProperty<Direction> FACING =
		BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	public static final BooleanProperty IN_WALL = BlockStateProperties.IN_WALL;

	public ContourFenceGateBlock(Properties pProperties) {
		super(pProperties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false)
			.setValue(FACING, Direction.NORTH).setValue(OPEN, false)
			.setValue(POWERED, false).setValue(IN_WALL, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING).add(OPEN).add(POWERED).add(IN_WALL));
	}

	/**
	 * Two end posts, two rails and a middle upright. An open gate folds
	 * its two leaves back along the posts, toward FACING.
	 */
	public static List<float[]> boxesFor(BlockState state) {
		Direction facing = state.getValue(FACING);
		int n = facing.getAxis().ordinal();
		int u = 2 - n;
		float drop = state.getValue(IN_WALL) ? -3f : 0f;
		List<float[]> out = new ArrayList<>(8);
		out.add(box(u, 0, 2, 0, 16, 6, 10));
		out.add(box(u, 14, 16, 0, 16, 6, 10));
		if (!state.getValue(OPEN)) {
			out.add(box(u, 2, 14, 6 + drop, 9 + drop, 7, 9));
			out.add(box(u, 2, 14, 12 + drop, 15 + drop, 7, 9));
			out.add(box(u, 6, 10, 9 + drop, 12 + drop, 7, 9));
			return out;
		}
		boolean ahead = facing.getAxisDirection()
			== Direction.AxisDirection.POSITIVE;
		float n0 = ahead ? 10 : 0, n1 = ahead ? 16 : 6;
		float tip0 = ahead ? 14 : 0, tip1 = ahead ? 16 : 2;
		for (float u0 = 0; u0 <= 14; u0 += 14) {
			out.add(box(u, u0, u0 + 2, 6 + drop, 9 + drop, n0, n1));
			out.add(box(u, u0, u0 + 2, 12 + drop, 15 + drop, n0, n1));
			out.add(box(u, u0, u0 + 2, 9 + drop, 12 + drop, tip0, tip1));
		}
		return out;
	}

	/** Box from its extent along the gate (axis u), height and depth. */
	private static float[] box(int u, float u0, float u1, float y0, float y1,
		float n0, float n1) {
		return u == 0 ? new float[]{u0, y0, n0, u1, y1, n1}
			: new float[]{n0, y0, u0, n1, y1, u1};
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return cachedShape(state, ContourFenceGateBlock::boxesFor);
	}

	/** An open gate lets everything through, a closed one stops jumps. */
	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level,
		BlockPos pos, CollisionContext ctx) {
		return state.getValue(OPEN)
			? net.minecraft.world.phys.shapes.Shapes.empty()
			: tallCollision(state, level, pos);
	}

	@Override
	public boolean isPathfindable(BlockState state,
		net.minecraft.world.level.BlockGetter level, BlockPos pos,
		net.minecraft.world.level.pathfinder.PathComputationType type) {
		return type == net.minecraft.world.level.pathfinder.PathComputationType.WATER
			? state.getValue(WATERLOGGED) : state.getValue(OPEN);
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	private static BlockState wallState(BlockState state, BlockGetter level,
		BlockPos pos) {
		boolean span = state.getValue(FACING).getAxis() == Direction.Axis.Z;
		Direction a = span ? Direction.EAST : Direction.NORTH;
		boolean w = level.getBlockState(pos.relative(a)).is(BlockTags.WALLS)
			|| level.getBlockState(pos.relative(a.getOpposite()))
				.is(BlockTags.WALLS);
		return state.setValue(IN_WALL, w);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		boolean powered = ctx.getLevel().hasNeighborSignal(ctx.getClickedPos());
		BlockState state = withWater(defaultBlockState()
			.setValue(FACING, ctx.getHorizontalDirection())
			.setValue(OPEN, powered).setValue(POWERED, powered), ctx);
		return wallState(state, ctx.getLevel(), ctx.getClickedPos());
	}

	@Override
	public BlockState updateShape(BlockState state, Direction dir,
		BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
		BlockPos pos, BlockPos neighborPos) {
		state = super.updateShape(state, dir, neighbor, level, pos, neighborPos);
		return dir.getAxis().isHorizontal()
			&& dir.getAxis() != state.getValue(FACING).getAxis()
				? wallState(state, level, pos) : state;
	}

	@Override
	public net.createcontour.compat.ItemInteractionResult useItemOn(ItemStack stack,
		BlockState state, Level level, BlockPos pos, Player player,
		net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
		if (!isSameMaterialClick(level, pos, stack, hit.getDirection())) {
			var r = super.useItemOn(stack, state, level, pos, player, hand, hit);
			if (r != net.createcontour.compat.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
				return r;
		}
		if (level.isClientSide)
			return net.createcontour.compat.ItemInteractionResult.SUCCESS;
		boolean open = !state.getValue(OPEN);
		// It always swings away from whoever opens it.
		if (open && player.getDirection() == state.getValue(FACING).getOpposite())
			state = state.setValue(FACING, player.getDirection());
		level.setBlock(pos, state.setValue(OPEN, open),
			Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		MovingPartSounds.gate(level, pos, player, open);
		return net.createcontour.compat.ItemInteractionResult.CONSUME;
	}

	/** Vanilla rule: only a change in power moves the gate. */
	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos,
		Block block, BlockPos fromPos, boolean isMoving) {
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(OPEN, powered)
				.setValue(POWERED, powered),
				Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
			if (powered != state.getValue(OPEN))
				MovingPartSounds.gate(level, pos, null, powered);
		}
		super.neighborChanged(state, level, pos, block, fromPos, isMoving);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return rotate(state, mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected BlockState wrenchTarget(BlockState state, ContourBlockEntity be) {
		return state.cycle(FACING);
	}

	@Override
	protected Block nextInFamily() {
		return null;
	}
}
