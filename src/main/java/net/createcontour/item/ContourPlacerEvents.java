package net.createcontour.item;

import net.createcontour.config.ContourConfig;
import net.createcontour.config.ContourRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Click bindings for the handheld tools. Vanilla spends LMB on
 * breaking; while a placer or texture gun is held the click is
 * repurposed - the event is cancelled on both sides (the tools never
 * break) and the server performs the gesture. The texture gun's RMB is
 * taken here too, before the target block's own interaction runs, so a
 * door or lever is painted instead of toggled.
 */
@EventBusSubscriber(modid = "create_contour")
public final class ContourPlacerEvents {

	private ContourPlacerEvents() {
	}

	/**
	 * LOWEST priority: a claim or protection mod that cancels the click
	 * has already spoken, and this handler is skipped.
	 */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		Player player = event.getEntity();
		ItemStack tool = event.getItemStack();
		boolean placer = tool.getItem() instanceof ContourPlacerItem;
		if (!placer && !(tool.getItem() instanceof ContourTextureGunItem))
			return;
		event.setCanceled(true); // the tools never mine
		// A held button repeats the click every tick (survival) or every
		// few ticks (creative); space placements like held right-clicks.
		if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
			|| event.getFace() == null
			|| player.getCooldowns().isOnCooldown(tool.getItem()))
			return;
		var level = event.getLevel();
		if (placer)
			player.getCooldowns().addCooldown(tool.getItem(),
				ContourConfig.PLACER_DELAY_TICKS.get());
		if (!ContourRules.mayUseTool(player, tool.getItem())) {
			ContourRules.tellToolOff(player, tool.getItem());
			return;
		}
		if (level.isClientSide()) {
			if (placer || ContourTextureGunItem.isPaintTarget(level, event.getPos()))
				kick(event.getHand());
			return;
		}
		if (!ToolAccess.mayEdit(level, player, event.getPos(), event.getFace(),
			tool))
			return;
		BlockHitResult hit = aimedAt(player, event.getPos(), event.getFace());
		if (placer)
			ContourPlacerItem.tryPlace(level, player, event.getHand(), hit);
		else
			ContourTextureGunItem.strip(level, player, hit);
	}

	/**
	 * Left clicks only report the block and face. Re-aiming along the
	 * player's view recovers the exact point, so the placer can pick
	 * corners and edges like a hand-placed shape; when the two sides
	 * disagree (lag), the middle of the face stands in.
	 */
	private static BlockHitResult aimedAt(Player player, BlockPos pos,
		Direction face) {
		if (player.pick(player.getBlockReach() + 1, 1f, false)
			instanceof BlockHitResult aim
			&& aim.getType() == HitResult.Type.BLOCK
			&& aim.getBlockPos().equals(pos) && aim.getDirection() == face)
			return aim;
		return new BlockHitResult(Vec3.atCenterOf(pos).add(
			Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)), face, pos,
			false);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!(event.getItemStack().getItem() instanceof ContourTextureGunItem))
			return;
		var level = event.getLevel();
		var player = event.getEntity();
		boolean sneaking = player.isShiftKeyDown();
		if (!sneaking && !ContourTextureGunItem.isPaintTarget(level, event.getPos()))
			return; // ordinary blocks keep their own interaction
		event.setCanceled(true);
		if (!ContourRules.mayUseTool(player, event.getItemStack().getItem())) {
			ContourRules.tellToolOff(player, event.getItemStack().getItem());
			event.setCancellationResult(InteractionResult.FAIL);
			return;
		}
		if (level.isClientSide()) {
			if (!sneaking)
				kick(event.getHand());
			event.setCancellationResult(InteractionResult.SUCCESS);
			return;
		}
		InteractionResult r;
		if (sneaking) // sampling only reads the world
			r = ContourTextureGunItem.sample(level, player,
				event.getItemStack(), event.getHitVec());
		else if (ToolAccess.mayEdit(level, player, event.getPos(),
			event.getHitVec().getDirection(), event.getItemStack()))
			r = ContourTextureGunItem.apply(level, player, event.getHand(),
				event.getHitVec());
		else
			r = InteractionResult.FAIL;
		event.setCancellationResult(r == InteractionResult.PASS
			? InteractionResult.FAIL : InteractionResult.CONSUME);
	}

	/** Client-only tool animation kick (spin burst), dist-guarded. */
	private static void kick(net.minecraft.world.InteractionHand hand) {
		if (FMLEnvironment.dist == Dist.CLIENT)
			net.createcontour.client.ContourToolAnimation.kick(hand);
	}
}
