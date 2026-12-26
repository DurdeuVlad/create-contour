package net.createcontour.network;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Server-authoritative packet registration. 1.20.1 Forge SimpleChannel
 * (main uses NeoForge payload registrars); same messages,
 * same handlers, protocol version "1" on both sides.
 */
public final class ContourNetwork {

	private static final String PROTOCOL = "1";

	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
		net.createcontour.compat.Compat.rl("create_contour", "main"),
		() -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

	private ContourNetwork() {
	}

	public static void register() {
		CHANNEL.messageBuilder(SignTextPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
			.encoder(SignTextPayload::encode)
			.decoder(SignTextPayload::decode)
			.consumerMainThread(ContourNetwork::handleSignText)
			.add();
		CHANNEL.messageBuilder(PlacerSelectPayload.class, 1, NetworkDirection.PLAY_TO_SERVER)
			.encoder(PlacerSelectPayload::encode)
			.decoder(PlacerSelectPayload::decode)
			.consumerMainThread(ContourNetwork::handlePlacerSelect)
			.add();
		// A 1.0 client doesn't know this one: it logs a line and plays on.
		CHANNEL.messageBuilder(ConfigPayload.class, 2, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(ConfigPayload::encode)
			.decoder(ConfigPayload::decode)
			.consumerMainThread((payload, ctx) -> {
				net.createcontour.config.ConfigSync.receive(payload);
				ctx.get().setPacketHandled(true);
			})
			.add();
	}

	public static void sendToAll(Object message) {
		CHANNEL.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(),
			message);
	}

	/** Client helper: 1.21's PacketDistributor.sendToServer. */
	public static void sendToServer(Object message) {
		CHANNEL.sendToServer(message);
	}

	private static void handlePlacerSelect(PlacerSelectPayload payload,
		Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context context = ctx.get();
		context.setPacketHandled(true);
		{
			Player player = context.getSender();
			if (player == null)
				return;
			for (var hand : new net.minecraft.world.InteractionHand[]{
				net.minecraft.world.InteractionHand.MAIN_HAND,
				net.minecraft.world.InteractionHand.OFF_HAND}) {
				ItemStack held = player.getItemInHand(hand);
				if (held.getItem() instanceof net.createcontour.item.ContourPlacerItem) {
					net.createcontour.item.ContourPlacerItem
						.setShape(held, payload.shape());
					return; // invalid ids are rejected inside setShape
				}
			}
		}
	}

	private static void handleSignText(SignTextPayload payload,
		Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context context = ctx.get();
		context.setPacketHandled(true);
		{
			Player player = context.getSender();
			if (player == null)
				return;
			BlockPos pos = payload.pos();
			// reach + distance gate: the edit UI can only target a sign
			// the player actually clicked
			if (!player.level().isLoaded(pos)
				|| !player.canReach(pos, 4.0)
				|| player.isSpectator() || !player.mayBuild()
				|| !player.level().mayInteract(player, pos))
				return;
			if (!(player.level().getBlockEntity(pos)
				instanceof net.createcontour.blockentity.ContourSignBlockEntity be))
				return;
			if (be.isFrozen())
				return;
			be.setLines(payload.lines().toArray(new String[0]));
		}
	}
}
