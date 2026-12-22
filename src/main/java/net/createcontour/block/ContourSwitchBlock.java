package net.createcontour.block;

import net.createcontour.blockentity.ContourBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lever and button: a redstone switch mounted on a floor, a ceiling or a
 * wall. While on it gives strong power to the block it is mounted on, as
 * the vanilla switches do, so the signal passes through that block.
 *
 * FACING points at the wall for wall mounts, and along the switch's long
 * axis for floor and ceiling mounts.
 */
public abstract class ContourSwitchBlock extends ContourBlock {

	public static final EnumProperty<AttachFace> FACE =
		BlockStateProperties.ATTACH_FACE;
	public static final EnumProperty<Direction> FACING =
		BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	protected ContourSwitchBlock(Properties pProperties) {
		super(pProperties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false)
			.setValue(FACE, AttachFace.FLOOR)
			.setValue(FACING, Direction.NORTH).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACE).add(FACING).add(POWERED));
	}

	/** Direction from the switch to the block that carries it. */
	private static Direction mount(BlockState state) {
		return switch (state.getValue(FACE)) {
			case FLOOR -> Direction.DOWN;
			case CEILING -> Direction.UP;
			default -> state.getValue(FACING);
		};
	}

	/**
	 * One box in the switch's own frame: l0..l1 along its length (up on a
	 * wall, FACING otherwise), w0..w1 across, d0..d1 away from the mount.
	 */
	protected static float[] mounted(BlockState state, float l0, float l1,
		float w0, float w1, float d0, float d1) {
		Direction mount = mount(state);
		Direction along = mount.getAxis().isVertical()
			? state.getValue(FACING) : Direction.UP;
		float[] b = {w0, w0, w0, w1, w1, w1};
		band(b, along.getOpposite(), l0, l1);
		band(b, mount, d0, d1);
		return b;
	}

	/** Limits b to near..far, measured from the cell's side `from`. */
	private static void band(float[] b, Direction from, float near, float far) {
		int i = from.getAxis().ordinal();
		boolean low = from.getAxisDirection()
			== Direction.AxisDirection.NEGATIVE;
		b[i] = low ? near : 16 - far;
		b[i + 3] = low ? far : 16 - near;
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level,
		BlockPos pos, CollisionContext ctx) {
		return Shapes.empty();
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected Direction mountSide(BlockState state) {
		return mount(state);
	}

	@Override
	protected BlockState turned(BlockState state,
		java.util.function.UnaryOperator<Direction> turn) {
		Direction mount = turn.apply(mount(state));
		if (mount.getAxis().isHorizontal())
			return state.setValue(FACE, AttachFace.WALL)
				.setValue(FACING, mount);
		Direction along = turn.apply(state.getValue(FACE) == AttachFace.WALL
			? Direction.UP : state.getValue(FACING));
		return state.setValue(FACE, mount == Direction.DOWN
			? AttachFace.FLOOR : AttachFace.CEILING)
			.setValue(FACING, along.getAxis().isHorizontal()
				? along : state.getValue(FACING));
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction mount = mount(state);
		return level.getBlockState(pos.relative(mount))
			.isFaceSturdy(level, pos.relative(mount), mount.getOpposite());
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction f = ctx.getClickedFace();
		AttachFace face = f == Direction.UP ? AttachFace.FLOOR
			: f == Direction.DOWN ? AttachFace.CEILING : AttachFace.WALL;
		Direction facing = face == AttachFace.WALL ? f.getOpposite()
			: ctx.getHorizontalDirection();
		BlockState state = withWater(defaultBlockState().setValue(FACE, face)
			.setValue(FACING, facing), ctx);
		return canSurvive(state, ctx.getLevel(), ctx.getClickedPos())
			? state : null;
	}

	/** Switches the signal and tells the neighbours of the mount too. */
	protected void setPowered(Level level, BlockPos pos, BlockState state,
		boolean powered) {
		level.setBlock(pos, state.setValue(POWERED, powered),
			Block.UPDATE_ALL);
		level.updateNeighborsAt(pos.relative(mount(state)), this);
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos,
		Direction dir) {
		return state.getValue(POWERED) ? 15 : 0;
	}

	/** `dir` points from the asking block to this one. */
	@Override
	public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos,
		Direction dir) {
		return state.getValue(POWERED) && dir == mount(state).getOpposite()
			? 15 : 0;
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos,
		BlockState newState, boolean isMoving) {
		if (!isMoving && state.getValue(POWERED) && !state.is(newState.getBlock())) {
			level.updateNeighborsAt(pos, this);
			level.updateNeighborsAt(pos.relative(mount(state)), this);
		}
		super.onRemove(state, level, pos, newState, isMoving);
	}

	/** The wrench turns floor and ceiling switches; a wall holds its own. */
	@Override
	protected BlockState wrenchTarget(BlockState state, ContourBlockEntity be) {
		return state.getValue(FACE) == AttachFace.WALL ? null
			: state.cycle(FACING);
	}

	@Override
	protected Block nextInFamily() {
		return null;
	}
}
