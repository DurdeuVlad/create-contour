package net.createcontour.client;

import net.createcontour.CreateContour;
import net.createcontour.config.ConfigFile;
import net.createcontour.config.ContourClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Takes in edits of the client settings while the game runs. */
@Mod.EventBusSubscriber(modid = CreateContour.MOD_ID, value = Dist.CLIENT)
public final class ContourClientConfigEdits {

	private static final ConfigFile FILE = new ConfigFile(
		"create_contour-client.toml", ContourClientConfig.SPEC,
		ContourClientConfigEdits::changed);
	private static int ticks;
	private static boolean blended;

	private ContourClientConfigEdits() {
	}

	@SubscribeEvent
	public static void onTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || ticks++ % 20 != 0)
			return;
		if (ticks == 1)
			blended = ContourClientConfig.BLEND_EDGES.get();
		FILE.check();
	}

	/** Seams are baked into chunk meshes, so those have to be rebuilt. */
	private static void changed() {
		if (blended == ContourClientConfig.BLEND_EDGES.get())
			return;
		blended = !blended;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null)
			mc.levelRenderer.allChanged();
	}
}
