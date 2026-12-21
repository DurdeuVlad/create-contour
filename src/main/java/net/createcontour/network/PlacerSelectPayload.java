package net.createcontour.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> server placer selection request. `shape` is the shape
 * ITEM id; the server validates it resolves to a ContourBlockItem
 * before writing it onto the held gun stack.
 */
public record PlacerSelectPayload(ResourceLocation shape) {

	public void encode(FriendlyByteBuf buf) {
		buf.writeResourceLocation(shape);
	}

	public static PlacerSelectPayload decode(FriendlyByteBuf buf) {
		return new PlacerSelectPayload(buf.readResourceLocation());
	}
}
