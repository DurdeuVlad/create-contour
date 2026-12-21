package net.createcontour.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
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

	@SubscribeEvent
	public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		var item = event.getItemStack().getItem();
		if (item instanceof ContourPlacerItem) {
			event.setCanceled(true);
			if (!event.getLevel().isClientSide())
				ContourPlacerItem.tryPlace(event.getLevel(), event.getEntity(),
					event.getHand(), event.getPos(), event.getFace());
			else if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START)
				kick(event.getHand());
			return;
		}
		if (item instanceof ContourTextureGunItem) {
			event.setCanceled(true);
			if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
				|| event.getFace() == null)
				return;
			if (event.getLevel().isClientSide()) {
				if (ContourTextureGunItem.isPaintTarget(event.getLevel(), event.getPos()))
					kick(event.getHand());
				return;
			}
			BlockHitResult hit = new BlockHitResult(
				Vec3.atCenterOf(event.getPos()), event.getFace(), event.getPos(), false);
			ContourTextureGunItem.strip(event.getLevel(), event.getEntity(), hit);
		}
	}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!(event.getItemStack().getItem() instanceof ContourTextureGunItem))
			return;
		var level = event.getLevel();
		var player = event.getEntity();
		boolean sneaking = player.isShiftKeyDown();
		if (!sneaking && !ContourTextureGunItem.isPaintTarget(level, event.getPos()))
			return; // ordinary blocks keep their own interaction
		event.setCanceled(true);
		if (level.isClientSide()) {
			if (!sneaking)
				kick(event.getHand());
			event.setCancellationResult(InteractionResult.SUCCESS);
			return;
		}
		InteractionResult r = sneaking
			? ContourTextureGunItem.sample(level, player, event.getItemStack(),
				event.getHitVec())
			: ContourTextureGunItem.apply(level, player, event.getHand(),
				event.getHitVec());
		event.setCancellationResult(r == InteractionResult.PASS
			? InteractionResult.FAIL : InteractionResult.CONSUME);
	}

	/** Client-only tool animation kick (spin burst), dist-guarded. */
	private static void kick(net.minecraft.world.InteractionHand hand) {
		if (FMLEnvironment.dist == Dist.CLIENT)
			net.createcontour.client.ContourToolAnimation.kick(hand);
	}
}
