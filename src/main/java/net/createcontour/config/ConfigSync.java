package net.createcontour.config;

import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.createcontour.network.ConfigPayload;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

/**
 * The loader sends server settings to a client once, when it joins. This
 * sends them again after every change, whether it came from the command or
 * from someone editing the file.
 */
public final class ConfigSync {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static Set<String> warned = Set.of();

	private ConfigSync() {
	}

	/** Runs on the file watcher's thread when the file was edited. */
	public static void onReload(ModConfigEvent.Reloading event) {
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (event.getConfig().getSpec() != ContourConfig.SERVER_SPEC
			|| server == null)
			return;
		server.execute(() -> {
			if (!ContourConfig.SERVER_SPEC.isLoaded())
				return; // the server stopped in the meantime
			warnAboutUnknownEntries();
			Map<String, String> values = new LinkedHashMap<>();
			for (ConfigKeys.Key key : ConfigKeys.all())
				values.put(key.name(), key.write());
			ConfigPayload payload = new ConfigPayload(values);
			for (var player : server.getPlayerList().getPlayers())
				if (player.connection.hasChannel(ConfigPayload.TYPE))
					PacketDistributor.sendToPlayer(player, payload);
		});
	}

	public static void onServerStarted(ServerStartedEvent event) {
		warnAboutUnknownEntries();
	}

	/** Once per entry, not after every change of something else. */
	private static void warnAboutUnknownEntries() {
		Set<String> unknown = new HashSet<>();
		for (ConfigKeys.Key key : ConfigKeys.all())
			for (String entry : key.unknownEntries())
				if (unknown.add(key.name() + entry)
					&& !warned.contains(key.name() + entry))
					LOGGER.warn("[contour] {} in create_contour-server.toml: "
						+ "nothing here is called {}, the entry does nothing",
						key.name(), entry);
		warned = unknown;
	}

	/** Client side. In single player both sides share one config. */
	public static void receive(ConfigPayload payload) {
		if (ServerLifecycleHooks.getCurrentServer() != null
			|| !ContourConfig.SERVER_SPEC.isLoaded())
			return;
		payload.values().forEach((name, raw) -> {
			ConfigKeys.Key key = ConfigKeys.find(name);
			try {
				if (key != null)
					key.receive(raw);
			} catch (ConfigKeys.Rejected e) {
				LOGGER.warn("[contour] server sent {} = {}", name, raw);
			}
		});
	}
}
