package net.createcontour;

import net.createcontour.config.ContourConfig;
import net.createcontour.network.ContourNetwork;
import net.createcontour.registry.ContourRegistries;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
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
		ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ContourConfig.SERVER_SPEC);
		modEventBus.addListener(
			(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) ->
				e.enqueueWork(net.createcontour.compat.CreateContraptions::register));
		modEventBus.addListener((RegisterGameTestsEvent e) ->
			e.register(net.createcontour.gametest.ContourGameTests.class));
	}
}
