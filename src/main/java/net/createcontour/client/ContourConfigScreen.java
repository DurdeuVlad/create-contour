package net.createcontour.client;

import net.createcontour.CreateContour;
import net.createcontour.config.ContourClientConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** The Config button in the mod list, and live redraw after a change. */
@Mod(value = CreateContour.MOD_ID, dist = Dist.CLIENT)
public final class ContourConfigScreen {

	private static boolean blended = true;

	public ContourConfigScreen(ModContainer container) {
		container.registerExtensionPoint(IConfigScreenFactory.class,
			ConfigurationScreen::new);
		container.getEventBus().addListener(ContourConfigScreen::onLoad);
		container.getEventBus().addListener(ContourConfigScreen::onReload);
	}

	private static void onLoad(ModConfigEvent.Loading event) {
		if (event.getConfig().getSpec() == ContourClientConfig.SPEC)
			blended = ContourClientConfig.BLEND_EDGES.get();
	}

	/** Seams are baked into chunk meshes, so those have to be rebuilt. */
	private static void onReload(ModConfigEvent.Reloading event) {
		if (event.getConfig().getSpec() != ContourClientConfig.SPEC
			|| blended == ContourClientConfig.BLEND_EDGES.get())
			return;
		blended = !blended;
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			if (mc.level != null)
				mc.levelRenderer.allChanged();
		});
	}
}
