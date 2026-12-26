package net.createcontour.block;

import java.util.List;
import net.createcontour.config.ContourConfig;
import net.createcontour.blockentity.ContourBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Material-bearing pressure plate: 14x14x1 plate, compressed to half
 * height while pressed. Detects living entities standing on it
 * (players and mobs; the server config can change what counts).
 * Redstone semantics match vanilla plates: 15-strength weak signal,
 * direct signal into the block below. Rechecks occupancy every
 * 20 ticks (server config) while powered; drops when the supporting block is removed.
 */
public class ContourPressurePlateBlock extends ContourBlock {

	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	/** Where an entity has to be to press the plate (vanilla box). */
	private static final AABB TOUCH =
		new AABB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 0.25, 15 / 16.0);

	public ContourPressurePlateBlock(Properties pProperties) {
		super(pProperties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false)
			.setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(POWERED));
	}

	/** Pixel-space boxes for collision AND render (single source). */
	public static List<float[]> boxesFor(BlockState state) {
		float h = state.getValue(POWERED) ? 0.5f : 1f;
		return List.of(new float[]{1, 0, 1, 15, h, 15});
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return cachedShape(state, ContourPressurePlateBlock::boxesFor);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level,
		BlockPos pos, CollisionContext ctx) {
		return net.minecraft.world.phys.shapes.Shapes.empty();
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below())
			.isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState state = withWater(defaultBlockState(), ctx);
		return canSurvive(state, ctx.getLevel(), ctx.getClickedPos()) ? state : null;
	}

	@Override
	protected Direction mountSide(BlockState state) {
		return Direction.DOWN;
	}

	/** Mobs and players press it, items do not (stone plate rule), unless
	 *  the server picked another trigger. */
	private static boolean pressed(Level level, BlockPos pos) {
		Class<? extends Entity> trigger = switch (ContourConfig.PLATE_TRIGGER.get()) {
			case LIVING -> LivingEntity.class;
			case PLAYERS -> Player.class;
			case EVERYTHING -> Entity.class;
		};
		return !level.getEntitiesOfClass(trigger,
			TOUCH.move(pos), e -> !e.isSpectator()
				&& !e.isIgnoringBlockTriggers()).isEmpty();
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos,
		Entity entity) {
		if (!level.isClientSide && !state.getValue(POWERED)
			&& pressed(level, pos))
			setPowered(level, pos, state, true);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos,
		RandomSource random) {
		if (!state.getValue(POWERED))
			return;
		if (pressed(level, pos))
			level.scheduleTick(pos, this, ContourConfig.PLATE_TICKS.get());
		else
			setPowered(level, pos, state, false);
	}

	/** A plate moved while pressed must still notice it is free again. */
	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos,
		BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		if (state.getValue(POWERED) && !oldState.is(this))
			level.scheduleTick(pos, this, ContourConfig.PLATE_TICKS.get());
	}

	private void setPowered(Level level, BlockPos pos, BlockState state,
		boolean powered) {
		level.setBlock(pos, state.setValue(POWERED, powered),
			Block.UPDATE_ALL);
		level.updateNeighborsAt(pos.below(), this);
		level.playSound(null, pos,
			powered ? net.minecraft.sounds.SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON
				: net.minecraft.sounds.SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF,
			net.minecraft.sounds.SoundSource.BLOCKS, 0.3f, powered ? 0.6f : 0.5f);
		if (powered)
			level.scheduleTick(pos, this, ContourConfig.PLATE_TICKS.get());
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos,
		Direction dir) {
		return state.getValue(POWERED) ? 15 : 0;
	}

	@Override
	public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos,
		Direction dir) {
		return state.getValue(POWERED) && dir == Direction.UP ? 15 : 0;
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos,
		BlockState newState, boolean isMoving) {
		if (!isMoving && state.getValue(POWERED) && !state.is(newState.getBlock()))
			for (BlockPos p : new BlockPos[]{pos, pos.below()})
				level.updateNeighborsAt(p, this);
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	protected Block nextInFamily() {
		return null;
	}
}
