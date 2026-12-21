package net.createcontour.compat;

import net.minecraft.world.InteractionResult;

/**
 * 1.20.1 stand-in for Minecraft 1.20.5+'s ItemInteractionResult, so the
 * shape blocks keep the same item-then-empty-hand interaction split as
 * the 1.21.1 line on main. Vanilla 1.20.1 only has Block.use(); the
 * bridge in {@link ItemUseTarget#bridgeUse} replays the 1.21 dispatch
 * order on top of it (useItemOn first, then useWithoutItem for the main
 * hand when the item pass asked for the default interaction).
 */
public enum ItemInteractionResult {
	SUCCESS,
	CONSUME,
	CONSUME_PARTIAL,
	PASS_TO_DEFAULT_BLOCK_INTERACTION,
	SKIP_DEFAULT_BLOCK_INTERACTION,
	FAIL;

	public boolean consumesAction() {
		return result().consumesAction();
	}

	public InteractionResult result() {
		return switch (this) {
			case SUCCESS -> InteractionResult.SUCCESS;
			case CONSUME -> InteractionResult.CONSUME;
			case CONSUME_PARTIAL -> InteractionResult.CONSUME_PARTIAL;
			case FAIL -> InteractionResult.FAIL;
			case PASS_TO_DEFAULT_BLOCK_INTERACTION, SKIP_DEFAULT_BLOCK_INTERACTION ->
				InteractionResult.PASS;
		};
	}

	public static ItemInteractionResult sidedSuccess(boolean clientSide) {
		return clientSide ? SUCCESS : CONSUME;
	}
}
