package net.createcontour.network;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;

/** Server -> client: every server setting after one of them changed. */
public record ConfigPayload(Map<String, String> values) {

	public void encode(FriendlyByteBuf buf) {
		buf.writeMap(values, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeUtf);
	}

	public static ConfigPayload decode(FriendlyByteBuf buf) {
		return new ConfigPayload(buf.readMap(LinkedHashMap::new,
			FriendlyByteBuf::readUtf, FriendlyByteBuf::readUtf));
	}
}
