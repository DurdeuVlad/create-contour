package net.createcontour.config;

import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.createcontour.network.ConfigPayload;
import net.createcontour.network.ContourNetwork;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

/**
 * The loader sends server settings to a client once, when it joins. This
 * sends them again after every change, whether it came from the command or
 * from someone editing the file.
 */
public final class ConfigSync {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String NAME = "create_contour-server.toml";
	public static final ConfigFile FILE = new ConfigFile(NAME,
		ContourConfig.SERVER_SPEC, ConfigSync::changed);
	private static Set<String> warned = Set.of();
	private static Map<String, String> sent = Map.of();

	private ConfigSync() {
	}

	public static void onServerStarted(ServerStartedEvent event) {
		sent = values();
		warnAboutUnknownEntries();
		FILE.check();
	}

	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.END
			&& event.getServer().getTickCount() % 20 == 0)
			FILE.check();
	}

	/** Just before Forge saves the settings of a world that closes. */
	public static void onUnloading(ModConfigEvent.Unloading event) {
		if (event.getConfig().getSpec() == ContourConfig.SERVER_SPEC)
			FILE.closing();
	}

	/** Tells every player, if anything is different from last time. */
	static void changed() {
		Map<String, String> now = values();
		if (now.equals(sent))
			return;
		sent = now;
		warnAboutUnknownEntries();
		ContourNetwork.sendToAll(new ConfigPayload(now));
	}

	private static Map<String, String> values() {
		Map<String, String> values = new LinkedHashMap<>();
		for (ConfigKeys.Key key : ConfigKeys.all())
			values.put(key.name(), key.write());
		return values;
	}

	/** Once per entry, not after every change of something else. */
	private static void warnAboutUnknownEntries() {
		Set<String> unknown = new HashSet<>();
		for (ConfigKeys.Key key : ConfigKeys.all())
			for (String entry : key.unknownEntries())
				if (unknown.add(key.name() + entry)
					&& !warned.contains(key.name() + entry))
					LOGGER.warn("[contour] {} in {}: nothing here is called {}, "
						+ "the entry does nothing", key.name(), NAME, entry);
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
