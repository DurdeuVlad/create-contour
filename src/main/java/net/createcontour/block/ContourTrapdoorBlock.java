package net.createcontour.block;

import java.util.List;
import net.createcontour.blockentity.ContourBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 3px openable plate. Closed: horizontal plate in the TOP or BOTTOM
 * half. Open: vertical plate hinged against the FACING side. Clicking
 * toggles (no material credit change); redstone power holds it open.
 * The wrench cycles FACING so a closed plate can be re-hinged.
 */
public class ContourTrapdoorBlock extends ContourBlock {

	public static final EnumProperty<Direction> FACING =
		BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public ContourTrapdoorBlock(Properties pProperties) {
		super(pProperties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false)
			.setValue(FACING, Direction.NORTH).setValue(HALF, Half.BOTTOM)
			.setValue(OPEN, false).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING).add(HALF).add(OPEN).add(POWERED));
	}

	/** Pixel-space boxes for collision AND render (single source). */
	public static List<float[]> boxesFor(BlockState state) {
		if (state.getValue(OPEN)) {
			return List.of(switch (state.getValue(FACING)) {
				case NORTH -> new float[]{0, 0, 0, 16, 16, 3};
				case SOUTH -> new float[]{0, 0, 13, 16, 16, 16};
				case EAST -> new float[]{13, 0, 0, 16, 16, 16};
				default -> new float[]{0, 0, 0, 3, 16, 16};
			});
		}
		return state.getValue(HALF) == Half.TOP
			? List.of(new float[]{0, 13, 0, 16, 16, 16})
			: List.of(new float[]{0, 0, 0, 16, 3, 16});
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return cachedShape(state, ContourTrapdoorBlock::boxesFor);
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction f = ctx.getHorizontalDirection().getOpposite();
		Half half = ctx.getClickedFace() == Direction.DOWN
			|| (ctx.getClickedFace().getAxis().isHorizontal()
				&& ctx.getClickLocation().y - ctx.getClickedPos().getY() > 0.5)
			? Half.TOP : Half.BOTTOM;
		boolean powered = ctx.getLevel().hasNeighborSignal(ctx.getClickedPos());
		return withWater(defaultBlockState().setValue(FACING, f)
			.setValue(HALF, half).setValue(OPEN, powered)
			.setValue(POWERED, powered), ctx);
	}

	/**
	 * Any click the shared material workflow does not consume toggles the
	 * plate: paintable stacks (materials, sneak+template) fall through to
	 * super first, so painting still works.
	 */
	@Override
	public net.createcontour.compat.ItemInteractionResult useItemOn(
		net.minecraft.world.item.ItemStack stack, BlockState state, Level level,
		BlockPos pos, Player player, net.minecraft.world.InteractionHand hand,
		BlockHitResult hit) {
		if (!isSameMaterialClick(level, pos, stack, hit.getDirection())) {
			var r = super.useItemOn(stack, state, level, pos, player, hand, hit);
			if (r != net.createcontour.compat.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
				return r;
		}
		if (!canManualOpen())
			return net.createcontour.compat.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level.isClientSide)
			return net.createcontour.compat.ItemInteractionResult.SUCCESS;
		state = state.cycle(OPEN);
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		MovingPartSounds.trapdoor(level, pos, player, !canManualOpen(),
			state.getValue(OPEN));
		return net.createcontour.compat.ItemInteractionResult.CONSUME;
	}

	@Override
	public boolean isPathfindable(BlockState state,
		net.minecraft.world.level.BlockGetter level, BlockPos pos,
		net.minecraft.world.level.pathfinder.PathComputationType type) {
		return type == net.minecraft.world.level.pathfinder.PathComputationType.WATER
			? state.getValue(WATERLOGGED) : state.getValue(OPEN);
	}

	/** An open trapdoor over a ladder on the same wall climbs like it. */
	@Override
	public boolean isLadder(BlockState state,
		net.minecraft.world.level.LevelReader level, BlockPos pos,
		net.minecraft.world.entity.LivingEntity entity) {
		if (!state.getValue(OPEN))
			return false;
		BlockState below = level.getBlockState(pos.below());
		Direction wall = state.getValue(FACING);
		// Contour ladders name their wall, vanilla ladders face away.
		if (below.getBlock() instanceof ContourLadderBlock)
			return below.getValue(ContourLadderBlock.FACING) == wall;
		return below.getBlock() instanceof net.minecraft.world.level.block.LadderBlock
			&& below.getValue(net.minecraft.world.level.block.LadderBlock.FACING)
				== wall.getOpposite();
	}

	/** Wooden trapdoors respond to hands; the iron variant is redstone-only. */
	protected boolean canManualOpen() {
		return true;
	}

	/** Vanilla trapdoor semantics: only a change in power moves the plate. */
	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos,
		Block block, BlockPos fromPos, boolean isMoving) {
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED)) {
			boolean moved = powered != state.getValue(OPEN);
			level.setBlock(pos, state.setValue(OPEN, powered).setValue(POWERED, powered),
				Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
			if (moved)
				MovingPartSounds.trapdoor(level, pos, null, !canManualOpen(),
					powered);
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
