package net.createcontour;

import net.createcontour.config.ConfigSync;
import net.createcontour.config.ContourClientConfig;
import net.createcontour.config.ContourCommands;
import net.createcontour.config.ContourConfig;
import net.createcontour.config.ContourModConfig;
import net.createcontour.config.ContourPermissions;
import net.createcontour.network.ContourNetwork;
import net.createcontour.registry.ContourRegistries;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Create: Contour - copycat-style shape blocks for Create.
 *
 * Common-side bootstrap: registers the shapes, their block entity
 * types, creative tab, network channel and the SERVER-authoritative
 * config. (ver/1.20.1: Forge 47 entry point; the 1.21.1 NeoForge line
 * on main receives the mod bus and container by constructor injection.)
 */
@Mod(CreateContour.MOD_ID)
public final class CreateContour {

	public static final String MOD_ID = "create_contour";

	public CreateContour() {
		IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
		ContourRegistries.register(modEventBus);
		ContourNetwork.register();
		ContourModConfig.register(ModConfig.Type.SERVER, ContourConfig.SERVER_SPEC);
		ContourModConfig.register(ModConfig.Type.CLIENT, ContourClientConfig.SPEC);
		modEventBus.addListener(ConfigSync::onUnloading);
		MinecraftForge.EVENT_BUS.addListener(ConfigSync::onServerStarted);
		MinecraftForge.EVENT_BUS.addListener(ConfigSync::onServerTick);
		MinecraftForge.EVENT_BUS.addListener(ContourCommands::register);
		MinecraftForge.EVENT_BUS.addListener(ContourPermissions::register);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,
			ContourPermissions::onLogin);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,
			ContourPermissions::onRespawn);
		modEventBus.addListener(
			(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) ->
				e.enqueueWork(net.createcontour.compat.CreateContraptions::register));
		modEventBus.addListener((RegisterGameTestsEvent e) ->
			e.register(net.createcontour.gametest.ContourGameTests.class));
	}
}
