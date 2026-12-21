package net.createcontour.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;

/**
 * Client-side "kick" timer for the handheld tools (issue #36). A
 * gesture (place, reclaim, paint, strip) records the render time per
 * hand; the item renderer turns the elapsed time into a short burst of
 * extra cog spin and glow, the way Create's own tools answer a use.
 * Only touched from client code or behind a Dist.CLIENT guard.
 */
public final class ContourToolAnimation {

	/** Burst length in ticks. */
	public static final float KICK_TICKS = 10f;

	private static final float[] lastKick = {-1000f, -1000f};

	private ContourToolAnimation() {
	}

	public static void kick(InteractionHand hand) {
		lastKick[hand.ordinal()] = now();
	}

	/**
	 * 1 right after a kick, easing to 0 over {@link #KICK_TICKS}; 0 when
	 * the hand has not fired recently.
	 */
	public static float progress(InteractionHand hand) {
		float t = (now() - lastKick[hand.ordinal()]) / KICK_TICKS;
		if (t < 0 || t >= 1)
			return 0f;
		float inv = 1f - t;
		return inv * inv;
	}

	/** Extra rotation in degrees accumulated by the current kick. */
	public static float kickAngle(InteractionHand hand) {
		float t = (now() - lastKick[hand.ordinal()]) / KICK_TICKS;
		if (t < 0)
			return 0f;
		t = Mth.clamp(t, 0f, 1f);
		// ease-out: one full extra turn spread over the burst
		return 360f * (1f - (1f - t) * (1f - t));
	}

	/** Client render time in ticks (game time + partial tick). */
	public static float now() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null)
			return 0f;
		return mc.level.getGameTime()
			+ mc.getTimer().getGameTimeDeltaPartialTick(true);
	}
}
