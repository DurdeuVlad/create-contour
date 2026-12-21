package net.createcontour.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Blocks that implement the 1.21-style split interaction on 1.20.1.
 * Their Block.use() override calls {@link #bridgeUse}, which mirrors
 * 1.21.1's ServerPlayerGameMode/MultiPlayerGameMode order exactly:
 * useItemOn; if it consumed, done; if it passed to default and this is
 * the main hand, useWithoutItem; anything else lets the held item's own
 * useOn run (PASS).
 */
public interface ItemUseTarget {

	ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
		BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit);

	default InteractionResult useWithoutItem(BlockState state, Level level,
		BlockPos pos, Player player, BlockHitResult hit) {
		return InteractionResult.PASS;
	}

	static InteractionResult bridgeUse(ItemUseTarget target, BlockState state,
		Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemInteractionResult r = target.useItemOn(player.getItemInHand(hand),
			state, level, pos, player, hand, hit);
		if (r.consumesAction())
			return r.result();
		if (r == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
			&& hand == InteractionHand.MAIN_HAND) {
			InteractionResult w = target.useWithoutItem(state, level, pos, player, hit);
			if (w.consumesAction())
				return w;
		}
		return InteractionResult.PASS;
	}

	/**
	 * Equivalent of 1.21's BlockState.useItemOn(stack, level, player,
	 * hand, hit) for callers that pass a stack other than the hand's
	 * (texture gun replay, GameTests). Blocks without the split API get
	 * the 1.21 Block default, PASS_TO_DEFAULT_BLOCK_INTERACTION.
	 */
	static ItemInteractionResult useItemOn(BlockState state, ItemStack stack,
		Level level, Player player, InteractionHand hand, BlockHitResult hit) {
		if (state.getBlock() instanceof ItemUseTarget t)
			return t.useItemOn(stack, state, level, hit.getBlockPos(), player, hand, hit);
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Equivalent of 1.21's BlockState.useWithoutItem(level, player, hit). */
	static InteractionResult useWithoutItem(BlockState state, Level level,
		Player player, BlockHitResult hit) {
		if (state.getBlock() instanceof ItemUseTarget t)
			return t.useWithoutItem(state, level, hit.getBlockPos(), player, hit);
		return state.use(level, player, InteractionHand.MAIN_HAND, hit);
	}
}
