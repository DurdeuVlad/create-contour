package net.createcontour.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * SERVER-authoritative config: every value affects shared state
 * (paint costs, transforms, placement), so the server spec
 * keeps all clients consistent.
 */
public final class ContourConfig {

	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

	public static final ForgeConfigSpec.BooleanValue CONSUME_MATERIAL = BUILDER
		.comment("When true, first material application consumes one matching",
			"material item per host shape unit (survival).")
		.define("consumeMaterial", true);

	public static final ForgeConfigSpec.BooleanValue ROTATE_TEXTURES = BUILDER
		.comment("When true, painted material block-state axes rotate with",
			"structure transforms (Create contraption rotate/mirror).")
		.define("rotateTextures", true);

	public static final ForgeConfigSpec.BooleanValue COPY_CLICKED_BLOCK = BUILDER
		.comment("When true, a freshly placed shape takes the look of the block",
			"it is placed against, if the player carries that block to pay for it.",
			"A block in the offhand always wins. Set to false to place shapes",
			"unpainted unless the offhand says otherwise.")
		.define("copyClickedBlock", true);

	public static final ForgeConfigSpec SERVER_SPEC = BUILDER.build();

	/**
	 * GameTest-only, in-memory value of consumeMaterial. Null in normal
	 * play. On Forge 1.20.1 ConfigValue#set autosaves the TOML file, and
	 * Forge's file watcher then reloads that file on its own thread
	 * (ConfigFileTypeHandler.ConfigWatcher: load + afterReload clears the
	 * cache). A test that flips the value can therefore see it snap back
	 * mid-test. Tests flip this field instead, which never touches disk.
	 */
	private static volatile Boolean consumeMaterialTestOverride;

	public static boolean consumeMaterial() {
		Boolean o = consumeMaterialTestOverride;
		return o != null ? o : CONSUME_MATERIAL.get();
	}

	/** GameTests only: set consumeMaterial in memory, never on disk. */
	public static void setConsumeMaterialForTests(boolean value) {
		consumeMaterialTestOverride = value;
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
