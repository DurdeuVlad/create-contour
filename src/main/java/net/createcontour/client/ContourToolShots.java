package net.createcontour.client;

import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.item.ContourTextureGunItem;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.slf4j.Logger;

/**
 * Opt-in visual capture of the handheld tools (issue #36), built for
 * headless CI (xvfb) as well as a local dev client:
 * {@code -Dcreate_contour.toolShots=true} (run config `toolShots`).
 *
 * From the title screen it creates a fresh creative superflat world,
 * builds a small painted scene, then steps through first-person,
 * third-person, GUI and paint/strip captures into
 * {@code <gameDir>/screenshots/tool-*.png} and closes the game. Every
 * world mutation runs on the integrated server thread.
 */
@EventBusSubscriber(modid = "create_contour", value = Dist.CLIENT)
public final class ContourToolShots {

	private static final Logger LOG = com.mojang.logging.LogUtils.getLogger();
	private static final String PROP = "create_contour.toolShots";
	private static final int SETTLE_TICKS = 120;
	private static final int STAGE_TICKS = 20;

	/** Scene origin: superflat surface (grass at y -61). */
	private static final BlockPos O = new BlockPos(0, -60, 0);

	private static boolean worldRequested;
	private static int ticks;
	private static int stage = -1;

	private ContourToolShots() {
	}

	private static boolean enabled() {
		return Boolean.getBoolean(PROP);
	}

	@SubscribeEvent
	public static void onScreenInit(ScreenEvent.Init.Post event) {
		if (!enabled() || worldRequested
			|| !(event.getScreen() instanceof TitleScreen))
			return;
		worldRequested = true;
		Minecraft mc = Minecraft.getInstance();
		String name = "ContourToolShots-" + System.currentTimeMillis();
		LOG.info("[contour-toolshots] creating world {}", name);
		GameRules rules = new GameRules();
		rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
		rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
		rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
		mc.createWorldOpenFlows().createFreshLevel(name,
			new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL,
				true, rules, WorldDataConfiguration.DEFAULT),
			new WorldOptions(36L, false, false),
			ra -> ra.registryOrThrow(Registries.WORLD_PRESET)
				.getHolderOrThrow(WorldPresets.FLAT).value()
				.createWorldDimensions(),
			event.getScreen());
	}

	/** Wall-clock watchdog: a capture run must never hang CI. */
	private static final long DEADLINE_MS = 8 * 60 * 1000L;
	private static final long START_MS = System.currentTimeMillis();

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		if (!enabled())
			return;
		Minecraft mc = Minecraft.getInstance();
		if (System.currentTimeMillis() - START_MS > DEADLINE_MS) {
			LOG.error("[contour-toolshots] TIMEOUT at stage {}", stage);
			mc.stop();
			return;
		}
		if (mc.level == null || mc.player == null
			|| mc.getSingleplayerServer() == null)
			return;
		ticks++;
		if (stage < 0) {
			if (ticks == 20)
				onServer(mc, ContourToolShots::buildScene);
			if (ticks < SETTLE_TICKS)
				return;
			// Start later to look at one part: -Dcreate_contour.toolShots.from=26
			stage = Integer.getInteger(PROP + ".from", 0);
			ticks = 0;
		}
		if (ticks % STAGE_TICKS != 0)
			return;
		runStage(mc, stage++);
	}

	private static void runStage(Minecraft mc, int s) {
		switch (s) {
			case 0 -> {
				mc.options.hideGui = false;
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				mc.player.getInventory().selected = 0;
				aim(mc, 0.5, -60, 2.5, 0.5, -59.5, -1.5);
			}
			case 1 -> grab(mc, "tool-placer-firstperson");
			case 2 -> {
				mc.player.getInventory().selected = 1;
				aim(mc, 0.5, -60, 2.5, 0.5, -59.5, -1.5);
			}
			case 3 -> grab(mc, "tool-texturegun-firstperson");
			case 4 -> {
				// kicked: cog burst + tank bob mid-animation
				ContourToolAnimation.kick(InteractionHand.MAIN_HAND);
			}
			case 5 -> grab(mc, "tool-texturegun-firstperson-kick");
			case 6 -> {
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				mc.player.getInventory().selected = 0;
				aim(mc, 0.5, -60, 2.5, 0.5, -59.5, 6.5);
			}
			case 7 -> grab(mc, "tool-placer-thirdperson");
			case 8 -> mc.player.getInventory().selected = 1;
			case 9 -> grab(mc, "tool-texturegun-thirdperson");
			case 10 -> {
				// side view of both tools held by armor stands (the
				// player camera can't orbit to a side angle)
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				mc.options.hideGui = true;
				aim(mc, -4.0, -59.6, 4.8, -4.0, -59.0, 2.0);
			}
			case 11 -> {
				grab(mc, "tool-thirdperson-side");
				mc.options.hideGui = false;
			}
			case 12 -> {
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				mc.setScreen(new Showcase());
			}
			case 13 -> grab(mc, "tool-gui");
			case 14 -> {
				mc.setScreen(null);
				mc.player.getInventory().selected = 1;
				aim(mc, 0.5, -59, 4.0, 0.5, -60.0, -2.0);
			}
			case 15 -> grab(mc, "tool-paint-before");
			case 16 -> onServer(mc, ContourToolShots::paintDemo);
			case 17 -> {
				ContourToolAnimation.kick(InteractionHand.MAIN_HAND);
			}
			case 18 -> grab(mc, "tool-paint-after");
			case 19 -> mc.setScreen(new ContourPlacerScreen());
			case 20 -> grab(mc, "tool-placer-screen");
			case 21 -> {
				if (mc.screen instanceof ContourPlacerScreen)
					for (char c : "slope".toCharArray())
						mc.screen.charTyped(c, 0);
			}
			case 22 -> grab(mc, "tool-placer-search");
			case 23 -> {
				mc.setScreen(null);
				mc.options.hideGui = true;
				onServer(mc, ContourToolShots::buildParts);
				aim(mc, 0.5, -60, 3.0, 0.5, -59.3, -2.0);
			}
			case 25 -> {
				grab(mc, "shapes-parts");
				aim(mc, 1.6, -59.2, 2.6, 0.5, -59.7, 0.5);
			}
			case 27 -> {
				grab(mc, "shapes-shared");
				checkSharedPieces(mc);
				onServer(mc, ContourToolShots::buildRide);
				aim(mc, -1.2, -58.4, 5.2, -4.0, -58.8, 3.0);
			}
			case 29 -> grab(mc, "shapes-riding");
			case 30 -> {
				mc.options.hideGui = false;
				checkPonderText();
				ponder(mc, ContourRegistries.CONTOUR_TEXTURE_GUN.get());
			}
			case 35 -> grab(mc, "ponder-painting-1");
			case 42 -> grab(mc, "ponder-painting-2");
			case 49 -> grab(mc, "ponder-painting-3");
			case 50 -> ponder(mc, ContourRegistries.CONTOUR_BYTE_ITEM.get());
			case 58 -> grab(mc, "ponder-combining-1");
			case 64 -> grab(mc, "ponder-combining-2");
			case 65 -> {
				mc.setScreen(null);
				onServer(mc, ContourToolShots::clearFillCell);
				mc.player.getInventory().selected = 4;
				aimAtFill(mc, 0.25, 0, 0.25);
			}
			case 66 -> clickFill(mc, 1);
			case 67 -> aimAtFill(mc, 0.75, 0, 0.25);
			case 68 -> clickFill(mc, 2);
			case 69 -> aimAtFill(mc, 0.25, 0, 0.75);
			case 70 -> {
				grab(mc, "fill-floor-preview");
				clickFill(mc, 3);
			}
			case 71 -> aimAtFill(mc, 0.75, 0.5, 0.25);
			case 72 -> {
				grab(mc, "fill-top-preview");
				clickFill(mc, 4);
			}
			case 73 -> {
				mc.player.getInventory().selected = 5;
				aimAtFill(mc, 0.75, 0, 0.75);
			}
			case 74 -> {
				grab(mc, "fill-placer-preview");
				checkFilled(mc, 4);
				mc.options.hideGui = true;
				onServer(mc, ContourToolShots::buildDarkCog);
				aim(mc, DARK_COG.getX() + 0.5, DARK_COG.getY() + 0.6,
					DARK_COG.getZ() + 1.3, DARK_COG.getX() + 0.5,
					DARK_COG.getY() + 0.5, DARK_COG.getZ() + 0.5);
			}
			case 77 -> {
				grab(mc, "cogwheel-night");
				checkDarkCog(mc);
				LOG.info("[contour-toolshots] COMPLETE");
				mc.stop();
			}
			default -> {
			}
		}
	}

	private static void onServer(Minecraft mc, java.util.function.Consumer<ServerLevel> job) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> {
			try {
				job.accept(server.overworld());
			} catch (RuntimeException e) {
				LOG.error("[contour-toolshots] server job failed", e);
			}
		});
	}

	private static void ponder(Minecraft mc,
		net.minecraft.world.item.Item about) {
		mc.setScreen(net.createmod.ponder.foundation.ui.PonderUI
			.of(new ItemStack(about)));
	}

	/** Every tutorial line must be in the lang file, or keys show. */
	private static void checkPonderText() {
		net.createmod.ponder.foundation.PonderIndex.getLangAccess()
			.provideLang("create_contour", (key, text) -> {
				if (!text.equals(net.minecraft.client.resources.language.I18n
					.get(key)))
					LOG.error("[contour-toolshots] MISSING TEXT {}: {}", key,
						text);
			});
	}

	// --- scene ---

	/** Moving parts, switches and signs in place of the demo rows. */
	private static void buildParts(ServerLevel level) {
		for (int x = -5; x <= 5; x++)
			for (int z = -4; z <= 0; z++)
				for (int y = 0; y <= 2; y++)
					level.setBlock(O.offset(x, y, z),
						Blocks.AIR.defaultBlockState(), 2);
		Block fence = ContourRegistries.CONTOUR_FENCE.get();
		var gate = ContourRegistries.CONTOUR_FENCE_GATE.get()
			.defaultBlockState();
		var open = net.minecraft.world.level.block.state.properties
			.BlockStateProperties.OPEN;
		var powered = net.minecraft.world.level.block.state.properties
			.BlockStateProperties.POWERED;
		var face = net.minecraft.world.level.block.state.properties
			.BlockStateProperties.ATTACH_FACE;
		var wall = net.minecraft.world.level.block.state.properties
			.AttachFace.WALL;
		put(level, -4, 0, -2, fence.defaultBlockState(), Blocks.OAK_PLANKS);
		put(level, -3, 0, -2, gate, Blocks.OAK_PLANKS);
		put(level, -2, 0, -2, fence.defaultBlockState(), Blocks.OAK_PLANKS);
		put(level, -1, 0, -2, gate.setValue(open, true), Blocks.OAK_PLANKS);
		put(level, 0, 0, -2, fence.defaultBlockState(), Blocks.OAK_PLANKS);
		var lever = ContourRegistries.CONTOUR_LEVER.get().defaultBlockState();
		put(level, 1, 0, -1, lever, Blocks.COPPER_BLOCK);
		put(level, 2, 0, -1, lever.setValue(powered, true),
			Blocks.COPPER_BLOCK);
		put(level, 1, 1, -4, lever.setValue(face, wall), Blocks.COPPER_BLOCK);
		put(level, 2, 1, -4, lever.setValue(face, wall)
			.setValue(powered, true), Blocks.COPPER_BLOCK);
		put(level, 3, 1, -4, ContourRegistries.CONTOUR_BUTTON.get()
			.defaultBlockState().setValue(face, wall), Blocks.COPPER_BLOCK);
		put(level, 4, 1, -4, ContourRegistries.CONTOUR_TORCH.get()
			.defaultBlockState().setValue(net.createcontour.block
				.ContourTorchBlock.FACING, Direction.NORTH), Blocks.OAK_PLANKS);
		var sign = ContourRegistries.CONTOUR_SIGN.get().defaultBlockState()
			.setValue(net.createcontour.block.ContourSignBlock.FACING,
				Direction.SOUTH);
		Block[] paints = {Blocks.OAK_PLANKS, Blocks.BLACKSTONE,
			Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE};
		for (int i = 0; i < 4; i++) {
			put(level, -4 + i, 1, -4, sign, paints[i]);
			if (level.getBlockEntity(O.offset(-4 + i, 1, -4))
				instanceof net.createcontour.blockentity.ContourSignBlockEntity be) {
				be.setLines(new String[]{"Station", "Platform " + i, "", ""});
				if (i >= 2)
					be.setColor(net.minecraft.world.item.DyeColor.RED);
				be.setGlowing(i == 3);
			}
		}
		buildShared(level);
	}

	/** The same cells and a sign, moved onto a bearing that is turning. */
	private static void buildRide(ServerLevel level) {
		BlockPos hub = O.offset(-4, 1, 3);
		var bearing = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation
			.fromNamespaceAndPath("create", "mechanical_bearing"));
		level.setBlock(hub.below(), bearing.defaultBlockState().setValue(
			net.minecraft.world.level.block.state.properties
				.BlockStateProperties.FACING, Direction.UP), 3);
		level.setBlock(hub, Blocks.SLIME_BLOCK.defaultBlockState(), 3);
		copy(level, O.offset(-1, 0, 0), hub.above());
		copy(level, O.offset(1, 0, 0), hub.east());
		copy(level, O.offset(0, 0, 0), hub.south());
		copy(level, O.offset(-4, 1, -4), hub.south().east());
		level.setBlock(hub.south().east().below(),
			Blocks.AIR.defaultBlockState(), 3);
		if (level.getBlockEntity(hub.below()) instanceof com.simibubi.create
			.content.contraptions.bearing.MechanicalBearingBlockEntity be) {
			be.assemble();
			LOG.info("[contour-toolshots] ride assembled {}",
				level.getBlockState(hub.above()).isAir());
		}
	}

	private static void copy(ServerLevel level, BlockPos from, BlockPos to) {
		var tag = level.getBlockEntity(from).saveWithFullMetadata(level.registryAccess());
		level.setBlock(to, level.getBlockState(from), 3);
		tag.putInt("x", to.getX());
		tag.putInt("y", to.getY());
		tag.putInt("z", to.getZ());
		level.getBlockEntity(to).loadWithComponents(tag, level.registryAccess());
	}

	/**
	 * Draws every shared cell the way a chunk does and stops the run when
	 * a piece's paint is missing: the stored data alone can look right
	 * while the piece is invisible.
	 */
	private static void checkSharedPieces(Minecraft mc) {
		for (int x = -1; x <= 2; x++) {
			BlockPos pos = O.offset(x, 0, 0);
			var state = mc.level.getBlockState(pos);
			if (!(mc.level.getBlockEntity(pos) instanceof ContourBlockEntity be)
				|| be.getOccupants().isEmpty())
				throw new IllegalStateException("no shared pieces at " + pos);
			var model = mc.getBlockRenderer().getBlockModel(state);
			var data = model.getModelData(mc.level, pos, state,
				be.getModelData());
			var rand = net.minecraft.util.RandomSource.create(42);
			var drawn = new java.util.HashSet<Object>();
			for (var type : model.getRenderTypes(state, rand, data)) {
				for (Direction side : Direction.values())
					model.getQuads(state, side, rand, data, type)
						.forEach(q -> drawn.add(q.getSprite()));
				model.getQuads(state, null, rand, data, type)
					.forEach(q -> drawn.add(q.getSprite()));
			}
			for (var piece : be.getOccupants())
				if (!drawn.contains(mc.getBlockRenderer()
					.getBlockModel(piece.material()).getParticleIcon(
						net.neoforged.neoforge.client.model.data.ModelData.EMPTY)))
					throw new IllegalStateException(state + " does not draw its "
						+ piece.material() + " piece");
		}
		LOG.info("[contour-toolshots] every shared piece is drawn");
	}

	/** The cell the player fills by hand, one byte per click. */
	private static final BlockPos FILL = O.offset(4, 0, 2);

	private static void clearFillCell(ServerLevel level) {
		level.setBlock(FILL, Blocks.AIR.defaultBlockState(), 3);
		var inv = level.getServer().getPlayerList().getPlayers().get(0)
			.getInventory();
		inv.setItem(4, new ItemStack(ContourRegistries.CONTOUR_BYTE_ITEM.get(),
			8));
		ItemStack placer = new ItemStack(ContourRegistries.CONTOUR_PLACER.get());
		ContourPlacerItem.setShape(placer, BuiltInRegistries.ITEM
			.getKey(ContourRegistries.CONTOUR_BYTE_ITEM.get()));
		inv.setItem(5, placer);
	}

	private static void aimAtFill(Minecraft mc, double x, double y, double z) {
		aim(mc, FILL.getX() + 0.5, FILL.getY(), FILL.getZ() + 2.4,
			FILL.getX() + x, FILL.getY() + y, FILL.getZ() + z);
	}

	/** Right-clicks whatever the crosshair is on, as the mouse does. */
	private static void clickFill(Minecraft mc, int wanted) {
		checkFilled(mc, wanted - 1);
		mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
			(net.minecraft.world.phys.BlockHitResult) mc.hitResult);
	}

	/** Runs a second after the click, so this is what the server sent. */
	private static void checkFilled(Minecraft mc, int wanted) {
		int got = mc.level.getBlockEntity(FILL) instanceof ContourBlockEntity be
			? be.occupiedOctants().size() : 0;
		if (got != wanted)
			throw new IllegalStateException("the hand-filled cell holds " + got
				+ " bytes instead of " + wanted);
		LOG.info("[contour-toolshots] hand-filled cell holds {}", got);
	}

	/** A painted cogwheel away from every lamp, at midnight. */
	private static final BlockPos DARK_COG = O.offset(-5, 0, 6);

	private static void buildDarkCog(ServerLevel level) {
		level.setDayTime(18000);
		level.getServer().forceTimeSynchronization();
		level.setBlock(DARK_COG, ContourRegistries.CONTOUR_COGWHEEL.get()
			.defaultBlockState().setValue(net.minecraft.world.level.block.state
				.properties.BlockStateProperties.AXIS, Direction.Axis.Y), 3);
		if (level.getBlockEntity(DARK_COG)
			instanceof net.createcontour.blockentity.ContourCogwheelBlockEntity be)
			be.applyPayload(Blocks.COPPER_BLOCK.defaultBlockState(), 0,
				Direction.NORTH, false);
	}

	/**
	 * Up to 1.1.0 the cog's mesh carried full light and glowed at night.
	 * The crosshair is on its hub, so the middle pixel is painted copper.
	 */
	private static void checkDarkCog(Minecraft mc) {
		try (var img = net.minecraft.client.Screenshot
			.takeScreenshot(mc.getMainRenderTarget())) {
			int red = img.getPixelRGBA(img.getWidth() / 2,
				img.getHeight() / 2) & 255;
			LOG.info("[contour-toolshots] cogwheel at night: red {}", red);
			if (red < 20 || red > 100)
				throw new IllegalStateException(
					"the painted cogwheel ignores the light around it: " + red);
		}
	}

	/** Cells holding several pieces, each with its own paint. */
	private static void buildShared(ServerLevel level) {
		Block[] mats = {Blocks.COPPER_BLOCK, Blocks.STONE_BRICKS,
			Blocks.WHITE_CONCRETE};
		put(level, -1, 0, 0, ContourRegistries.CONTOUR_BYTE.get()
			.defaultBlockState(), Blocks.OAK_PLANKS);
		put(level, 0, 0, 0, ContourRegistries.CONTOUR_PANEL.get()
			.defaultBlockState(), Blocks.OAK_PLANKS);
		if (level.getBlockEntity(O.offset(-1, 0, 0))
			instanceof ContourBlockEntity be) {
			int n = 0;
			for (int o = 0; o < 8 && n < mats.length; o++)
				if (be.canMergeOccupant(
					ContourBlockEntity.OccupantKind.BYTE, o)
					&& be.addByteOccupant(o, mats[n].defaultBlockState(), 1))
					n++;
			LOG.info("[contour-toolshots] shared bytes added {}", n);
		}
		if (level.getBlockEntity(O.offset(0, 0, 0))
			instanceof ContourBlockEntity be)
			for (int slot = 0; slot < 24; slot++)
				if (be.addPanelOccupant(slot, 0,
					mats[0].defaultBlockState(), 1))
					break;
		put(level, 2, 0, 0, ContourRegistries.CONTOUR_FLAT_PANE.get()
			.defaultBlockState(), Blocks.OAK_PLANKS);
		if (level.getBlockEntity(O.offset(2, 0, 0))
			instanceof ContourBlockEntity be)
			for (int axis = 0; axis < 3; axis++)
				if (be.canMergeOccupant(
					ContourBlockEntity.OccupantKind.PANE, axis)
					&& be.addPaneOccupant(axis,
						mats[0].defaultBlockState(), 1))
					break;
		var board = ContourRegistries.CONTOUR_BOARD.get().defaultBlockState()
			.setValue(net.createcontour.block.ContourBoardBlock.DOWN, true)
			.setValue(net.createcontour.block.ContourBoardBlock.NORTH, true)
			.setValue(net.createcontour.block.ContourBoardBlock.WEST, true);
		level.setBlock(O.offset(1, 0, 0), board, 3);
		if (level.getBlockEntity(O.offset(1, 0, 0))
			instanceof ContourBlockEntity be) {
			be.addBoardOccupant(Direction.DOWN.get3DDataValue(),
				mats[0].defaultBlockState(), 1);
			be.addBoardOccupant(Direction.NORTH.get3DDataValue(),
				mats[1].defaultBlockState(), 1);
			be.addBoardOccupant(Direction.WEST.get3DDataValue(),
				Blocks.OAK_PLANKS.defaultBlockState(), 1);
		}
	}

	private static void put(ServerLevel level, int x, int y, int z,
		net.minecraft.world.level.block.state.BlockState state, Block paint) {
		level.setBlock(O.offset(x, y, z), state, 3);
		if (level.getBlockEntity(O.offset(x, y, z))
			instanceof ContourBlockEntity be)
			be.applyPayload(paint.defaultBlockState(), 0, Direction.NORTH,
				false);
	}

	/** Demo row at z=-2: three shapes painted stone bricks. */
	private static final BlockPos[] ROW = {
		O.offset(-2, 0, -2), O.offset(0, 0, -2), O.offset(2, 0, -2)};

	private static void buildScene(ServerLevel level) {
		level.setDayTime(6000);
		for (int x = -6; x <= 6; x++)
			for (int z = -6; z <= 6; z++) {
				level.setBlock(O.offset(x, -1, z),
					Blocks.SMOOTH_STONE.defaultBlockState(), 3);
				for (int y = 0; y <= 3; y++)
					level.setBlock(O.offset(x, y, z),
						Blocks.AIR.defaultBlockState(), 3);
			}
		// backdrop wall
		for (int x = -6; x <= 6; x++)
			for (int y = 0; y <= 3; y++)
				level.setBlock(O.offset(x, y, -5),
					Blocks.WHITE_CONCRETE.defaultBlockState(), 3);
		shape(level, ROW[0], ContourRegistries.CONTOUR_STAIRS.get(),
			Blocks.STONE_BRICKS);
		shape(level, ROW[1], ContourRegistries.CONTOUR_SLOPE.get(),
			Blocks.STONE_BRICKS);
		shape(level, ROW[2], ContourRegistries.CONTOUR_DOME.get(),
			Blocks.STONE_BRICKS);
		// a second row of finished shapes for the backdrop
		shape(level, O.offset(-2, 0, -4), ContourRegistries.CONTOUR_STAIRS.get(),
			Blocks.OAK_PLANKS);
		shape(level, O.offset(0, 0, -4), ContourRegistries.CONTOUR_SLOPE.get(),
			Blocks.COPPER_BLOCK);
		shape(level, O.offset(2, 0, -4), ContourRegistries.CONTOUR_DOME.get(),
			Blocks.POLISHED_ANDESITE);

		// armor stands holding the tools, facing east, right hand south
		var server = level.getServer();
		var src = server.createCommandSourceStack().withSuppressedOutput();
		server.getCommands().performPrefixedCommand(src,
			"summon armor_stand -5.0 -60 2.0 {ShowArms:1b,NoBasePlate:1b,"
				+ "NoGravity:1b,Rotation:[-90f,0f],HandItems:[{id:\"create_contour:contour_placer\","
				+ "count:1,components:{\"minecraft:custom_data\":{contour_shape:"
				+ "\"create_contour:contour_stairs\"}}},{}]}");
		server.getCommands().performPrefixedCommand(src,
			"summon armor_stand -3.0 -60 2.0 {ShowArms:1b,NoBasePlate:1b,"
				+ "NoGravity:1b,Rotation:[-90f,0f],HandItems:[{id:\"create_contour:contour_texture_gun\","
				+ "count:1,components:{\"minecraft:custom_data\":{contour_paint:"
				+ "\"minecraft:oak_planks\"}}},{}]}");

		ServerPlayer p = level.getServer().getPlayerList().getPlayers().get(0);
		p.getInventory().clearContent();
		ItemStack placer = new ItemStack(ContourRegistries.CONTOUR_PLACER.get());
		ContourPlacerItem.setShape(placer, BuiltInRegistries.ITEM
			.getKey(ContourRegistries.CONTOUR_STAIRS_ITEM.get()));
		ItemStack gun = new ItemStack(ContourRegistries.CONTOUR_TEXTURE_GUN.get());
		ContourTextureGunItem.setPaint(gun, Blocks.OAK_PLANKS.defaultBlockState());
		ItemStack empty = new ItemStack(ContourRegistries.CONTOUR_TEXTURE_GUN.get());
		p.getInventory().setItem(0, placer);
		p.getInventory().setItem(1, gun);
		p.getInventory().setItem(2, empty);
		p.getInventory().setItem(3, new ItemStack(Blocks.OAK_PLANKS, 64));
		LOG.info("[contour-toolshots] scene built");
	}

	private static void shape(ServerLevel level, BlockPos pos, Block shape,
		Block material) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(pos, shape.defaultBlockState(), 3);
		if (level.getBlockEntity(pos) instanceof ContourBlockEntity be)
			be.applyPayload(material.defaultBlockState(), 0, Direction.NORTH,
				false);
	}

	/** Gun repaints the left shape with oak planks, strips the middle. */
	private static void paintDemo(ServerLevel level) {
		ServerPlayer p = level.getServer().getPlayerList().getPlayers().get(0);
		p.getInventory().selected = 1;
		var paint = ContourTextureGunItem.apply(level, p, InteractionHand.MAIN_HAND,
			top(ROW[0]));
		var strip = ContourTextureGunItem.strip(level, p, top(ROW[1]));
		ItemStack copper = new ItemStack(ContourRegistries.CONTOUR_TEXTURE_GUN.get());
		ContourTextureGunItem.setPaint(copper, Blocks.COPPER_BLOCK.defaultBlockState());
		p.setItemInHand(InteractionHand.OFF_HAND, copper);
		var paint2 = ContourTextureGunItem.apply(level, p, InteractionHand.OFF_HAND,
			top(ROW[2]));
		p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		LOG.info("[contour-toolshots] paint={} strip={} paint2={} materials={},{},{}",
			paint, strip, paint2, material(level, ROW[0]), material(level, ROW[1]),
			material(level, ROW[2]));
	}

	private static String material(ServerLevel level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof ContourBlockEntity be
			? String.valueOf(BuiltInRegistries.BLOCK.getKey(be.getMaterial().getBlock()))
			: "none";
	}

	private static BlockHitResult top(BlockPos pos) {
		return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.49, 0),
			Direction.UP, pos, false);
	}

	// --- camera + capture ---

	/** Feet position + look target; derives yaw/pitch from the eye. */
	private static void aim(Minecraft mc, double fx, double fy, double fz,
		double tx, double ty, double tz) {
		double dx = tx - fx, dy = ty - (fy + 1.62), dz = tz - fz;
		double h = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
		mc.player.getAbilities().flying = true;
		mc.player.moveTo(fx, fy, fz, yaw, pitch);
		mc.player.setYHeadRot(yaw);
		mc.player.setYBodyRot(yaw);
		ServerPlayer sp = mc.getSingleplayerServer().getPlayerList()
			.getPlayer(mc.player.getUUID());
		if (sp != null)
			mc.getSingleplayerServer().execute(() -> {
				sp.getAbilities().flying = true;
				sp.teleportTo(fx, fy, fz);
				sp.setYRot(yaw);
				sp.setXRot(pitch);
			});
	}

	private static void grab(Minecraft mc, String name) {
		java.io.File dir = new java.io.File(mc.gameDirectory, "screenshots");
		dir.mkdirs();
		java.io.File out = new java.io.File(dir, name + ".png");
		try (com.mojang.blaze3d.platform.NativeImage img =
				net.minecraft.client.Screenshot
					.takeScreenshot(mc.getMainRenderTarget())) {
			img.writeToFile(out);
			LOG.info("[contour-toolshots] shot {} -> {}", name, out);
		} catch (Exception e) {
			LOG.error("[contour-toolshots] shot {} failed", name, e);
		}
	}

	/**
	 * GUI capture: both tools drawn at 6x (their real GUI transform),
	 * plus a hotbar-sized row with the slot decorators.
	 */
	private static final class Showcase extends Screen {

		Showcase() {
			super(Component.literal("Contour tools"));
		}

		@Override
		public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
			g.fill(0, 0, width, height, 0xFF2B2F36);
			var inv = Minecraft.getInstance().player.getInventory();
			ItemStack[] tools = {inv.getItem(0), inv.getItem(1), inv.getItem(2)};
			int big = 6;
			int cell = 16 * big + 12;
			int x0 = (width - cell * tools.length) / 2;
			for (int i = 0; i < tools.length; i++) {
				var pose = g.pose();
				pose.pushPose();
				pose.translate(x0 + i * cell + 6, 20, 0);
				pose.scale(big, big, 1);
				g.renderItem(tools[i], 0, 0);
				pose.popPose();
				g.drawCenteredString(font, tools[i].getHoverName(),
					x0 + i * cell + cell / 2, 20 + 16 * big + 4, 0xFFFFFF);
			}
			// hotbar row at 2x with slot decorators
			int hx = (width - 9 * 20 * 2) / 2;
			int hy = height - 60;
			var pose = g.pose();
			pose.pushPose();
			pose.translate(hx, hy, 0);
			pose.scale(2, 2, 1);
			for (int i = 0; i < 9; i++) {
				g.fill(i * 20, 0, i * 20 + 18, 18, 0xFF8B8B8B);
				ItemStack s = inv.getItem(i);
				g.renderItem(s, i * 20 + 1, 1);
				g.renderItemDecorations(font, s, i * 20 + 1, 1);
			}
			pose.popPose();
		}

		@Override
		public boolean isPauseScreen() {
			return false;
		}
	}
}
