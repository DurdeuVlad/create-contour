package net.createcontour.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * Redstone lever: a base plate with a two-piece handle that leans one
 * way while off and the other way while on (up and down on a wall).
 * Any click that does not paint flips it.
 */
public class ContourLeverBlock extends ContourSwitchBlock {

	public ContourLeverBlock(Properties pProperties) {
		super(pProperties);
	}

	/** Pixel-space boxes for outline AND render (single source). */
	public static List<float[]> boxesFor(BlockState state) {
		float lean = state.getValue(POWERED) ? -1f : 1f;
		return List.of(
			mounted(state, 4, 12, 5, 11, 0, 3),
			mounted(state, 7 + 1.5f * lean, 9 + 1.5f * lean, 7, 9, 3, 6),
			mounted(state, 7 + 3 * lean, 9 + 3 * lean, 7, 9, 6, 9));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext ctx) {
		return cachedShape(state, ContourLeverBlock::boxesFor);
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
		boolean on = !state.getValue(POWERED);
		setPowered(level, pos, state, on);
		level.playSound(null, pos, SoundEvents.LEVER_CLICK,
			SoundSource.BLOCKS, 0.3f, on ? 0.6f : 0.5f);
		return ItemInteractionResult.CONSUME;
	}
}
