package net.createcontour.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Who may change what with the handheld tools. The placer and texture gun
 * act from click events, before vanilla runs its own checks, so they ask
 * the same questions here: reach, spawn protection, world border,
 * adventure and spectator mode, and the block-break event that land-claim
 * mods listen to.
 */
public final class ToolAccess {

	private ToolAccess() {
	}

	/** May this player change the block at pos from the given face? */
	public static boolean mayEdit(Level level, Player player, BlockPos pos,
		Direction face, ItemStack tool) {
		return !player.isSpectator()
			&& player.canInteractWithBlock(pos, 1.0)
			&& level.mayInteract(player, pos)
			&& player.mayUseItemAt(pos, face, tool);
	}

	/** May this player take the block at pos out of the world? */
	public static boolean mayBreak(Level level, Player player, BlockPos pos,
		BlockState state) {
		if (!player.mayBuild() || !level.mayInteract(player, pos))
			return false;
		var event = new BlockEvent.BreakEvent(level, pos, state, player);
		return !NeoForge.EVENT_BUS.post(event).isCanceled();
	}
}
