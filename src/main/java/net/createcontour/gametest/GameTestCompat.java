package net.createcontour.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/** 1.20.1 equivalents of GameTestHelper helpers added in 1.20.5+. */
public final class GameTestCompat {

	private GameTestCompat() {
	}

	/**
	 * 1.21 GameTestCompat.mockPlayer(GameTestHelper, GameType): same anonymous mock
	 * player, with spectator/creative answers taken from the game type
	 * (1.20.1's no-arg version always reports creative).
	 */
	public static Player mockPlayer(GameTestHelper h, GameType type) {
		return new Player(h.getLevel(), BlockPos.ZERO, 0.0F,
			new GameProfile(UUID.randomUUID(), "test-mock-player")) {
			@Override
			public boolean isSpectator() {
				return type == GameType.SPECTATOR;
			}

			@Override
			public boolean isCreative() {
				return type.isCreative();
			}

			@Override
			public boolean isLocalPlayer() {
				return true;
			}
		};
	}
}
