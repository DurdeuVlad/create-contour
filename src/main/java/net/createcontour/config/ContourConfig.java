package net.createcontour.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * SERVER-authoritative config: every value affects shared state
 * (paint costs, transforms, placement), so the server spec
 * keeps all clients consistent.
 */
public final class ContourConfig {

	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	public static final ModConfigSpec.BooleanValue CONSUME_MATERIAL = BUILDER
		.comment("When true, first material application consumes one matching",
			"material item per host shape unit (survival).")
		.define("consumeMaterial", true);

	public static final ModConfigSpec.BooleanValue ROTATE_TEXTURES = BUILDER
		.comment("When true, painted material block-state axes rotate with",
			"structure transforms (Create contraption rotate/mirror).")
		.define("rotateTextures", true);

	public static final ModConfigSpec.BooleanValue COPY_CLICKED_BLOCK = BUILDER
		.comment("When true, a freshly placed shape takes the look of the block",
			"it is placed against, if the player carries that block to pay for it.",
			"A block in the offhand always wins. Set to false to place shapes",
			"unpainted unless the offhand says otherwise.")
		.define("copyClickedBlock", true);

	public static final ModConfigSpec SERVER_SPEC = BUILDER.build();

	public static boolean consumeMaterial() {
		return CONSUME_MATERIAL.get();
	}

	public static boolean rotateTextures() {
		return ROTATE_TEXTURES.get();
	}

	public static boolean copyClickedBlock() {
		return COPY_CLICKED_BLOCK.get();
	}

	private ContourConfig() {
	}
}
