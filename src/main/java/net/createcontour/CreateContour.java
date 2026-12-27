package net.createcontour;

import net.createcontour.config.ConfigSync;
import net.createcontour.config.ContourClientConfig;
import net.createcontour.config.ContourCommands;
import net.createcontour.config.ContourConfig;
import net.createcontour.config.ContourPermissions;
import net.createcontour.config.RecentChanges;
import net.createcontour.registry.ContourRegistries;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Create: Contour - copycat-style shape blocks for Create.
 *
 * Common-side bootstrap: registers the three first shapes, their block
 * entity type, creative tab and the SERVER-authoritative config.
 * Client-side model wrappers and QoL gestures land in later batches.
 */
@Mod(CreateContour.MOD_ID)
public final class CreateContour {

	public static final String MOD_ID = "create_contour";

	public CreateContour(IEventBus modEventBus, ModContainer container) {
		ContourRegistries.register(modEventBus);
		container.registerConfig(ModConfig.Type.SERVER, ContourConfig.SERVER_SPEC);
		container.registerConfig(ModConfig.Type.CLIENT, ContourClientConfig.SPEC);
		modEventBus.addListener(RecentChanges::onReload); // before ConfigSync
		modEventBus.addListener(ConfigSync::onReload);
		NeoForge.EVENT_BUS.addListener(ConfigSync::onServerStarted);
		NeoForge.EVENT_BUS.addListener(ContourCommands::register);
		NeoForge.EVENT_BUS.addListener(ContourPermissions::register);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,
			ContourPermissions::onLogin);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,
			ContourPermissions::onRespawn);
		modEventBus.addListener(
			(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) ->
				e.enqueueWork(net.createcontour.compat.CreateContraptions::register));
		modEventBus.addListener((net.neoforged.neoforge.event.RegisterGameTestsEvent e) ->
			e.register(net.createcontour.gametest.ContourGameTests.class));
	}
}
