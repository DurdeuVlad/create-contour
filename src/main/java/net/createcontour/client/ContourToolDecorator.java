package net.createcontour.client;

import net.createcontour.config.ContourClientConfig;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.item.ContourTextureGunItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.IItemDecorator;

/**
 * Slot overlay for the handheld tools (issue #36): the placer shows its
 * selected shape, the texture gun its loaded paint, as a half-size icon
 * in the slot's lower right corner, so the payload reads in the hotbar
 * without hovering. An empty texture gun draws nothing.
 */
public final class ContourToolDecorator implements IItemDecorator {

	public static final ContourToolDecorator INSTANCE = new ContourToolDecorator();

	private ContourToolDecorator() {
	}

	@Override
	public boolean render(GuiGraphics graphics, Font font, ItemStack stack,
		int x, int y) {
		if (!ContourClientConfig.TOOL_ICONS.get())
			return false;
		ItemStack icon = ItemStack.EMPTY;
		if (stack.getItem() instanceof ContourPlacerItem)
			icon = new ItemStack(ContourPlacerItem.selectedBlock(stack));
		else if (stack.getItem() instanceof ContourTextureGunItem) {
			Block paint = ContourTextureGunItem.loadedPaint(stack);
			if (paint != null)
				icon = new ItemStack(paint);
		}
		if (icon.isEmpty())
			return false;
		var pose = graphics.pose();
		pose.pushPose();
		pose.translate(x + 8, y + 8, 160);
		pose.scale(0.5f, 0.5f, 1f);
		graphics.renderItem(icon, 0, 0);
		pose.popPose();
		return false;
	}
}
