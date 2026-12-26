package net.createcontour.block;

import java.util.List;
import net.createcontour.config.ContourConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.createcontour.compat.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Redstone button: a 6x4 press plate, 2px proud, sinking to 1px while
 * pressed. A click that does not paint presses it for 20 ticks (stone
 * button timing). Arrows do not press it, as with stone buttons.
 */
public class ContourButtonBlock extends ContourSwitchBlock {


	public ContourButtonBlock(Properties pProperties) {
		super(pProperties);
	}

	/** Pixel-space boxes for outline AND render (single source). */
	public static List<float[]> boxesFor(BlockState state) {
		return List.of(mounted(state, 6, 10, 5, 11, 0,
			state.getValue(POWERED) ? 1 : 2));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return cachedShape(state, ContourButtonBlock::boxesFor);
	}

	@Override
	public ItemInteractionResult useItemOn(ItemStack stack,
		BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		if (!isSameMaterialClick(level, pos, stack, hit.getDirection())) {
			var r = super.useItemOn(stack, state, level, pos, player, hand, hit);
			if (r != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
				return r;
		}
		if (level.isClientSide)
			return ItemInteractionResult.SUCCESS;
		if (state.getValue(POWERED))
			return ItemInteractionResult.CONSUME;
		setPowered(level, pos, state, true);
		level.scheduleTick(pos, this, ContourConfig.BUTTON_TICKS.get());
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON,
			SoundSource.BLOCKS, 0.3f, 0.6f);
		return ItemInteractionResult.CONSUME;
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos,
		RandomSource random) {
		if (!state.getValue(POWERED))
			return;
		setPowered(level, pos, state, false);
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_OFF,
			SoundSource.BLOCKS, 0.3f, 0.5f);
	}

	/** A button moved while pressed (contraption, schematic) lets go. */
	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos,
		BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		if (state.getValue(POWERED) && !oldState.is(this))
			level.scheduleTick(pos, this, ContourConfig.BUTTON_TICKS.get());
	}
}
