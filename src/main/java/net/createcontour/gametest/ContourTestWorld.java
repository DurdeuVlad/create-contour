package net.createcontour.gametest;

import net.minecraft.Util;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.server.level.ServerLevel;

/**
 * Waits before each batch until the chunks of its tests run. Minecraft
 * 1.20.1 starts the tests at once, while chunks at the edge of the grid
 * may stay asleep for most of the 100 ticks a test gets: buttons there
 * never let go in time and dropped items cannot be found. Later versions
 * wait on their own.
 */
@net.minecraftforge.gametest.GameTestHolder("create_contour")
public class ContourTestWorld {

	private static final long PATIENCE_MS = 60_000;

	@BeforeBatch(batch = "defaultBatch")
	public static void wakeDefault(ServerLevel level) {
		wake(level);
	}

	@BeforeBatch(batch = "contour_config")
	public static void wakeConfig(ServerLevel level) {
		wake(level);
	}

	private static void wake(ServerLevel level) {
		long until = Util.getMillis() + PATIENCE_MS;
		while (!level.getForcedChunks().longStream()
			.allMatch(chunk -> awake(level, chunk))) {
			if (Util.getMillis() > until)
				throw new IllegalStateException("test chunks never woke up");
			// Loading needs all three: chunk work, the server's own queue
			// (it reads the entities) and a level tick, which takes them
			// in. No test has started, so none of them loses time to it.
			while (level.getChunkSource().pollTask()) {
				// more chunk work may be ready
			}
			long pause = Util.getMillis() + 5;
			level.getServer().managedBlock(() -> Util.getMillis() > pause);
			level.tick(() -> true);
		}
	}

	/** Do scheduled ticks and entity searches work in this chunk? */
	private static boolean awake(ServerLevel level, long chunk) {
		return level.areEntitiesLoaded(chunk)
			&& level.getChunkSource().isPositionTicking(chunk);
	}
}
