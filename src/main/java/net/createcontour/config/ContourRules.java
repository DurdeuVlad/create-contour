package net.createcontour.config;

import net.createcontour.CreateContour;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.item.ContourTextureGunItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The questions the rest of the mod asks the server's settings. */
public final class ContourRules {

	static final BlockList SHAPES = new BlockList(ContourConfig.SERVER_SPEC,
		ContourConfig.DISABLED_SHAPES, CreateContour.MOD_ID);
	static final BlockList PAINTS = new BlockList(ContourConfig.SERVER_SPEC,
		ContourConfig.DISABLED_PAINTS, "minecraft");

	private ContourRules() {
	}

	public static boolean isShapeAllowed(Block shape) {
		return !SHAPES.contains(shape.defaultBlockState());
	}

	public static boolean isPaintAllowed(BlockState paint) {
		return !PAINTS.contains(paint);
	}

	/**
	 * May this player use this handheld tool? The server also asks its
	 * permission mod; a client only knows the synced settings.
	 */
	public static boolean mayUseTool(@Nullable Player player, Item tool) {
		if (tool instanceof ContourPlacerItem)
			return ContourConfig.PLACER_ENABLED.get()
				&& ContourPermissions.may(player, ContourPermissions.PLACER);
		if (tool instanceof ContourTextureGunItem)
			return ContourConfig.GUN_ENABLED.get()
				&& ContourPermissions.may(player, ContourPermissions.TEXTURE_GUN);
		return true;
	}

	public static void tellToolOff(@Nullable Player player, Item tool) {
		tell(player, Component.translatable("create_contour.rules.tool_off",
			tool.getDescription()));
	}

	public static void tellShapeOff(@Nullable Player player, Block shape) {
		tell(player, Component.translatable("create_contour.rules.shape_off",
			shape.getName()));
	}

	/** Action bar, from the server only so it shows once. */
	private static void tell(@Nullable Player player, Component text) {
		if (player instanceof ServerPlayer)
			player.displayClientMessage(
				text.copy().withStyle(ChatFormatting.RED), true);
	}
}
