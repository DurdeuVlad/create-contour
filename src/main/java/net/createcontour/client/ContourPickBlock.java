package net.createcontour.client;

import net.createcontour.CreateContour;
import net.createcontour.config.ContourRules;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.network.PlacerSelectPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pick block with the Contour Placer in hand loads the shape under the
 * crosshair into the placer, in survival as well as creative.
 */
@EventBusSubscriber(modid = CreateContour.MOD_ID, value = Dist.CLIENT)
public final class ContourPickBlock {

	private ContourPickBlock() {
	}

	@SubscribeEvent
	public static void onPick(InputEvent.InteractionKeyMappingTriggered event) {
		Minecraft mc = Minecraft.getInstance();
		if (!event.isPickBlock() || mc.player == null || mc.level == null
			|| !(mc.player.getMainHandItem().getItem()
				instanceof ContourPlacerItem)
			|| !(mc.hitResult instanceof BlockHitResult hit)
			|| hit.getType() != HitResult.Type.BLOCK)
			return;
		Item shape = mc.level.getBlockState(hit.getBlockPos()).getBlock()
			.asItem();
		if (!(shape instanceof ContourBlockItem item)
			|| !ContourRules.isShapeAllowed(item.getBlock())
			|| !ContourRules.mayUseTool(mc.player,
				mc.player.getMainHandItem().getItem()))
			return;
		event.setCanceled(true);
		event.setSwingHand(false);
		ContourPlacerScreen.remember(shape);
		PacketDistributor.sendToServer(new PlacerSelectPayload(
			BuiltInRegistries.ITEM.getKey(shape)));
		mc.player.displayClientMessage(Component.translatable(
			"item.create_contour.contour_placer.shape",
			shape.getDescription()), true);
	}
}
