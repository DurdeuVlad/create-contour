package net.createcontour.client.ponder;

import net.createcontour.CreateContour;
import java.util.Set;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.registry.ContourRegistries;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.registration.SharedTextRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder plugin: registers Contour tutorial scenes against the items they
 * teach. Client-side only; discovered through PonderIndex in
 * ContourClient#onClientSetup.
 */
public class ContourPonderPlugin implements PonderPlugin {

	private static final Set<String> SHARES_ITS_BLOCK = Set.of("contour_byte",
		"contour_byte_panel", "contour_panel", "contour_half_panel",
		"contour_flat_pane", "contour_board", "contour_layers",
		"contour_half_layer", "contour_slice", "contour_slope_layer");

	@Override
	public String getModId() {
		return CreateContour.MOD_ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.addStoryBoard(ContourRegistries.CONTOUR_PLACER.getId(), "placer",
			ContourPonderScenes::placer);
		helper.addStoryBoard(ContourRegistries.CONTOUR_BLANK_ITEM.getId(), "placer",
			ContourPonderScenes::placer);
		helper.addStoryBoard(ContourRegistries.CONTOUR_TEXTURE_GUN.getId(),
			"placer", ContourPonderScenes::painting);
		helper.addStoryBoard(ContourRegistries.CONTOUR_BLANK_ITEM.getId(),
			"placer", ContourPonderScenes::painting);
		for (var shape : ContourRegistries.ITEMS.getEntries()) {
			if (!(shape.get() instanceof ContourBlockItem))
				continue;
			if (SHARES_ITS_BLOCK.contains(shape.getId().getPath()))
				helper.addStoryBoard(shape.getId(), "placer",
					ContourPonderScenes::combining);
			helper.addStoryBoard(shape.getId(), "placer",
				ContourPonderScenes::painting);
		}
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
	}

	@Override
	public void registerSharedText(SharedTextRegistrationHelper helper) {
	}
}
