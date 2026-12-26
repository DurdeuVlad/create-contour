package net.createcontour.config;

import net.createcontour.CreateContour;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;
import org.jetbrains.annotations.Nullable;

/**
 * Nodes for permission mods such as LuckPerms. Without one, everybody may
 * use the tools and operators (level 2) may change settings.
 */
public final class ContourPermissions {

	private static final int CONFIG_LEVEL = 2;

	public static final PermissionNode<Boolean> PLACER = everyone("placer");
	public static final PermissionNode<Boolean> TEXTURE_GUN = everyone("texture_gun");
	public static final PermissionNode<Boolean> CONFIG = new PermissionNode<>(
		CreateContour.MOD_ID, "config", PermissionTypes.BOOLEAN,
		(player, id, context) -> player != null
			&& player.hasPermissions(CONFIG_LEVEL));

	private ContourPermissions() {
	}

	private static PermissionNode<Boolean> everyone(String name) {
		return new PermissionNode<>(CreateContour.MOD_ID, name,
			PermissionTypes.BOOLEAN, (player, id, context) -> true);
	}

	public static void register(PermissionGatherEvent.Nodes event) {
		event.addNodes(PLACER, TEXTURE_GUN, CONFIG);
	}

	/** Machines and clients have no permissions of their own: allowed. */
	static boolean may(@Nullable Player player, PermissionNode<Boolean> node) {
		if (!(player instanceof ServerPlayer sp) || player instanceof FakePlayer)
			return true;
		// The first command list goes out before a joining player is in the
		// world, when a permission mod may not know them yet: use the default.
		return sp.isAddedToLevel() ? PermissionAPI.getPermission(sp, node)
			: node.getDefaultResolver().resolve(sp, sp.getUUID());
	}

	/** The command list after a death is also built too early. */
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		showCommand(event.getEntity());
	}

	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		showCommand(event.getEntity());
	}

	/** Shows the command to those who have the node but are no operator. */
	private static void showCommand(Player entity) {
		if (entity instanceof ServerPlayer player
			&& !player.hasPermissions(CONFIG_LEVEL) && may(player, CONFIG))
			player.server.getCommands().sendCommands(player);
	}

	/** Console and command blocks go by their level alone. */
	static boolean mayConfigure(CommandSourceStack source) {
		return source.getEntity() instanceof ServerPlayer player
			? may(player, CONFIG) : source.hasPermission(CONFIG_LEVEL);
	}
}
