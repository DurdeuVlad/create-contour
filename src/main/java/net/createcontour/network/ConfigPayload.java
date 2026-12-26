package net.createcontour.network;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server -> client: every server setting after one of them changed. */
public record ConfigPayload(Map<String, String> values)
	implements CustomPacketPayload {

	public static final Type<ConfigPayload> TYPE = new Type<>(
		ResourceLocation.fromNamespaceAndPath("create_contour", "config"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ConfigPayload>
		STREAM_CODEC = ByteBufCodecs.<io.netty.buffer.ByteBuf, String, String,
			Map<String, String>>map(LinkedHashMap::new,
				ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8)
			.map(ConfigPayload::new, ConfigPayload::values).cast();

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
