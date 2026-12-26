package net.createcontour.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Looks each player picks for themselves, `create_contour-client.toml`. */
public final class ContourClientConfig {

	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

	public static final ForgeConfigSpec.BooleanValue PREVIEW;
	public static final ForgeConfigSpec.BooleanValue PREVIEW_ARROW;
	public static final ForgeConfigSpec.ConfigValue<String> PREVIEW_COLOR;
	public static final ForgeConfigSpec.IntValue PREVIEW_FILL_PERCENT;
	public static final ForgeConfigSpec.IntValue PREVIEW_LINE_PERCENT;
	public static final ForgeConfigSpec.BooleanValue TOOL_ICONS;
	public static final ForgeConfigSpec.BooleanValue BLEND_EDGES;

	static {
		BUILDER.comment("The see-through shape that shows where a piece will go.")
			.push("placementPreview");
		PREVIEW = BUILDER.comment("Show the preview at all.",
				"Default: true")
			.define("enabled", true);
		PREVIEW_ARROW = BUILDER
			.comment("Show the arrow that says which way the piece will face.",
				"Default: true")
			.define("showArrow", true);
		PREVIEW_COLOR = BUILDER.comment("Colour of the filling, as #RRGGBB.",
				"Default: #8CBFFF")
			.define("fillColor", "#8CBFFF", o -> o instanceof String s
				&& s.matches("#[0-9a-fA-F]{6}"));
		PREVIEW_FILL_PERCENT = BUILDER
			.comment("How solid the filling is, in percent. 0 hides it.")
			.defineInRange("fillOpacityPercent", 25, 0, 100);
		PREVIEW_LINE_PERCENT = BUILDER
			.comment("How solid the outline is, in percent. 0 hides it.")
			.defineInRange("outlineOpacityPercent", 90, 0, 100);
		BUILDER.pop();

		BUILDER.comment("How tools and shapes look.").push("looks");
		TOOL_ICONS = BUILDER
			.comment("Show the chosen shape or loaded paint as a small icon on the",
				"Contour Placer and the Contour Texture Gun.",
				"Default: true")
			.define("toolIcons", true);
		BLEND_EDGES = BUILDER
			.comment("Let the texture run on between neighbouring shapes with the same",
				"paint. Set to false if a resource pack looks wrong at the seams.",
				"Default: true")
			.define("blendEdges", true);
		BUILDER.pop();
	}

	public static final ForgeConfigSpec SPEC = BUILDER.build();

	private ContourClientConfig() {
	}
}
