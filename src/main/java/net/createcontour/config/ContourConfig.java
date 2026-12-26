package net.createcontour.config;

import java.util.List;
import java.util.regex.Pattern;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * SERVER-authoritative rules, `create_contour-server.toml`. Every value
 * affects shared state (costs, transforms, what may be placed), so the
 * server decides and {@link ConfigSync} tells clients about changes.
 *
 * Adding a value here is all it takes to add a setting: /contour config
 * reads this spec through {@link ConfigKeys}. The first three keys are
 * older than the sections and keep their place, or existing files would
 * fall back to defaults.
 */
public final class ContourConfig {

	/** What sets off a Contour pressure plate. */
	public enum PlateTrigger {
		LIVING, PLAYERS, EVERYTHING
	}

	private static final Pattern ENTRY = Pattern.compile(
		"\\*|[a-z0-9_.-]+:\\*|#?([a-z0-9_.-]+:)?[a-z0-9_./-]+");

	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

	public static final ForgeConfigSpec.BooleanValue CONSUME_MATERIAL = BUILDER
		.comment("When true, first material application consumes one matching",
			"material item per host shape unit (survival).",
			"Default: true")
		.define("consumeMaterial", true);

	public static final ForgeConfigSpec.BooleanValue ROTATE_TEXTURES = BUILDER
		.comment("When true, painted material block-state axes rotate with",
			"structure transforms (Create contraption rotate/mirror).",
			"Default: true")
		.define("rotateTextures", true);

	public static final ForgeConfigSpec.BooleanValue COPY_CLICKED_BLOCK = BUILDER
		.comment("When true, a freshly placed shape takes the look of the block",
			"it is placed against, if the player carries that block to pay for it.",
			"A block in the offhand always wins. Set to false to place shapes",
			"unpainted unless the offhand says otherwise.",
			"Default: true")
		.define("copyClickedBlock", true);

	public static final ForgeConfigSpec.BooleanValue PLACER_ENABLED;
	public static final ForgeConfigSpec.IntValue PLACER_BLANKS;
	public static final ForgeConfigSpec.IntValue PLACER_DELAY_TICKS;
	public static final ForgeConfigSpec.BooleanValue PLACER_RECLAIM;
	public static final ForgeConfigSpec.BooleanValue GUN_ENABLED;
	public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_SHAPES;
	public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_PAINTS;
	public static final ForgeConfigSpec.IntValue BUTTON_TICKS;
	public static final ForgeConfigSpec.IntValue PLATE_TICKS;
	public static final ForgeConfigSpec.EnumValue<PlateTrigger> PLATE_TRIGGER;

	static {
		BUILDER.comment("The Contour Placer.").push("placer");
		PLACER_ENABLED = BUILDER
			.comment("When false, nobody can use the Contour Placer. Shapes can still",
				"be placed by hand.",
				"Default: true")
			.define("enabled", true);
		PLACER_BLANKS = BUILDER
			.comment("How many Contour Blanks the placer uses up per shape in survival.",
				"Taking a shape back always returns one blank. With 0 the placer is",
				"free, and shapes it placed still drop as items.")
			.defineInRange("blanksPerShape", 1, 0, 64);
		PLACER_DELAY_TICKS = BUILDER
			.comment("Ticks between two placements while the button is held",
				"(20 ticks = 1 second).")
			.defineInRange("placeDelayTicks", 4, 1, 200);
		PLACER_RECLAIM = BUILDER
			.comment("When false, right-clicking a shape with the placer no longer",
				"picks it up. Breaking it and the wrench work as always.",
				"Default: true")
			.define("reclaimShapes", true);
		BUILDER.pop();

		BUILDER.comment("The Contour Texture Gun.").push("textureGun");
		GUN_ENABLED = BUILDER
			.comment("When false, nobody can use the Contour Texture Gun. Shapes can",
				"still be painted by hand.",
				"Default: true")
			.define("enabled", true);
		BUILDER.pop();

		BUILDER.comment("Which shapes players may build with.").push("shapes");
		DISABLED_SHAPES = BUILDER
			.comment("Shapes that players, machines, the wrench and the Schematicannon",
				"can't place. Shapes that already stand in the world stay and can be",
				"broken. Entries: a shape id, a block #tag, or * for every shape.",
				"Example: [\"create_contour:contour_ghost\", \"create_contour:contour_one_way\"]",
				"turns off walk-through blocks and one-way windows on a PvP server.",
				"Default: []")
			.defineListAllowEmpty("disabled", List.of(), ContourConfig::isEntry);
		BUILDER.pop();

		BUILDER.comment("Which looks shapes may take.").push("paint");
		DISABLED_PAINTS = BUILDER
			.comment("Blocks that can't be used as paint, on top of the block tag",
				"create_contour:unpaintable. Shapes that already wear one keep it.",
				"Entries: a block id, a block #tag, modid:* for a whole mod, or * for",
				"every block. Example: [\"minecraft:bedrock\", \"#c:ores\"]",
				"Default: []")
			.defineListAllowEmpty("disabled", List.of(), ContourConfig::isEntry);
		BUILDER.pop();

		BUILDER.comment("Buttons and pressure plates.").push("redstone");
		BUTTON_TICKS = BUILDER
			.comment("How long a Contour Button stays pressed, in ticks",
				"(stone buttons: 20, wooden ones: 30).")
			.defineInRange("buttonPressTicks", 20, 1, 1200);
		PLATE_TICKS = BUILDER
			.comment("How long a Contour Pressure Plate stays pressed before it checks",
				"whether it is free again, in ticks.")
			.defineInRange("pressurePlateTicks", 20, 1, 1200);
		PLATE_TRIGGER = BUILDER
			.comment("What presses a Contour Pressure Plate: LIVING (players and mobs,",
				"like stone), PLAYERS, or EVERYTHING (items too, like wood).",
				"Default: LIVING")
			.defineEnum("pressurePlateTrigger", PlateTrigger.LIVING);
		BUILDER.pop();
	}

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

	/** Shape of a list entry; whether it exists is checked elsewhere. */
	public static boolean isEntry(Object o) {
		return o instanceof String s && ENTRY.matcher(s).matches();
	}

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
