package net.createcontour.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Client -> server sign line update. Server-side validation owns the
 * outcome: distance, BE type and per-line length are all re-checked;
 * a client can only write text to a sign it is actually near.
 */
public record SignTextPayload(BlockPos pos, List<String> lines) {

	/** Same cap as main's ByteBufCodecs.list(4): at most four lines. */
	private static final int MAX_LINES = 4;

	public void encode(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
		int n = Math.min(MAX_LINES, lines.size());
		buf.writeVarInt(n);
		for (int i = 0; i < n; i++)
			buf.writeUtf(lines.get(i));
	}

	public static SignTextPayload decode(FriendlyByteBuf buf) {
		BlockPos pos = buf.readBlockPos();
		int n = buf.readVarInt();
		if (n < 0 || n > MAX_LINES)
			throw new IllegalArgumentException("sign_text: " + n + " lines");
		List<String> lines = new ArrayList<>(n);
		for (int i = 0; i < n; i++)
			lines.add(buf.readUtf());
		return new SignTextPayload(pos, lines);
	}
}
