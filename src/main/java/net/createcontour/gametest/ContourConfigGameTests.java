package net.createcontour.gametest;

import com.electronwill.nightconfig.toml.TomlFormat;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import net.createcontour.block.ContourBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.config.ConfigKeys;
import net.createcontour.config.ConfigSync;
import net.createcontour.config.ContourConfig;
import net.createcontour.item.ContourPlacerEvents;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.item.ContourTextureGunItem;
import net.createcontour.material.MaterialSafety;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Server settings: the defaults are what the mod did before it had them,
 * each one does what its comment says, and /contour config reads, changes
 * and saves them. Tests share one config, so every change is undone in
 * the tick that made it.
 */
@net.minecraftforge.gametest.GameTestHolder("create_contour")
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public class ContourConfigGameTests {

	private static final BlockPos P = new BlockPos(2, 1, 2);

	/**
	 * Runs with settings changed ("key", "value", ...), on a copy that isn't
	 * the file: on Forge every change would be written to disk.
	 */
	private static void with(Runnable test, String... settings) {
		var file = ConfigSync.FILE.open();
		try {
			ContourConfig.SERVER_SPEC.setConfig(TomlFormat.instance()
				.createParser().parse(TomlFormat.instance().createWriter()
					.writeToString(file)));
			for (int i = 0; i < settings.length; i += 2)
				ConfigKeys.find(settings[i]).set(settings[i + 1]);
			test.run();
		} catch (ConfigKeys.Rejected e) {
			throw new IllegalStateException(e.reason().getString());
		} finally {
			ContourConfig.SERVER_SPEC.setConfig(file);
		}
	}

	private static Player player(GameTestHelper h, ItemStack held) {
		Player p = GameTestCompat.mockPlayer(h, GameType.SURVIVAL);
		p.setPos(Vec3.atCenterOf(h.absolutePos(P.south(2))));
		p.getInventory().clearContent();
		p.setItemInHand(InteractionHand.MAIN_HAND, held);
		return p;
	}

	private static BlockHitResult top(GameTestHelper h, BlockPos rel) {
		BlockPos abs = h.absolutePos(rel);
		return new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0),
			Direction.UP, abs, false);
	}

	private static InteractionResult useHeld(GameTestHelper h, Player p,
		BlockPos rel) {
		return p.getMainHandItem().useOn(new UseOnContext(p,
			InteractionHand.MAIN_HAND, top(h, rel)));
	}

	private static ItemStack placer() {
		return new ItemStack(ContourRegistries.CONTOUR_PLACER.get());
	}

	private static ItemStack blanks(int n) {
		return new ItemStack(ContourRegistries.CONTOUR_BLANK_ITEM.get(), n);
	}

	private static int blanks(Player p) {
		return p.getInventory()
			.countItem(ContourRegistries.CONTOUR_BLANK_ITEM.get());
	}

	/** An update must not change how a server plays. */
	@GameTest(template = "test_empty")
	public void configDefaultsAreTheOldRules(GameTestHelper h) {
		List<String> found = new ArrayList<>();
		for (ConfigKeys.Key key : ConfigKeys.all()) {
			found.add(key.name() + "=" + key.standard());
			h.assertTrue(key.comment().length() > 20,
				key.name() + " has no explanation");
		}
		h.assertTrue(found.equals(List.of("consumeMaterial=true",
			"rotateTextures=true", "copyClickedBlock=true", "placer.enabled=true",
			"placer.blanksPerShape=1", "placer.placeDelayTicks=4",
			"placer.reclaimShapes=true", "textureGun.enabled=true",
			"shapes.disabled=[]", "paint.disabled=[]",
			"redstone.buttonPressTicks=20", "redstone.pressurePlateTicks=20",
			"redstone.pressurePlateTrigger=LIVING")), "settings: " + found);
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void disabledShapeCannotBeBuilt(GameTestHelper h) {
		h.setBlock(P, Blocks.STONE);
		h.setBlock(P.east(), Blocks.STONE);
		Block ghost = ContourRegistries.CONTOUR_GHOST.get();
		with(() -> {
			Player p = player(h, new ItemStack(ghost, 3));
			h.assertTrue(!useHeld(h, p, P).consumesAction(), "ghost placed");
			h.assertTrue(h.getBlockState(P.above()).isAir(), "ghost in world");
			h.assertTrue(p.getMainHandItem().getCount() == 3, "ghost used up");
			ItemStack gun = placer();
			h.assertTrue(!ContourPlacerItem.setShape(gun,
				BuiltInRegistries.BLOCK.getKey(ghost)), "placer took the ghost");
			// everything else still works
			p = player(h, new ItemStack(ContourRegistries.CONTOUR_POST.get()));
			h.assertTrue(useHeld(h, p, P).consumesAction(), "post refused");
			// a shape from before the ban stays, and can be broken
			h.setBlock(P.east().above(), ghost);
			var be = (ContourBlockEntity) h.getBlockEntity(P.east().above());
			h.assertTrue(((ContourBlock) ghost).ledgerDrops(be.getBlockState(), be)
				.size() == 1, "old ghost lost its drop");
			h.assertTrue(be.getRequiredItems(be.getBlockState()).isInvalid(),
				"cannon would print the ghost");
		}, "shapes.disabled", "contour_ghost");
		// a placer that was set to the shape before the ban
		ItemStack gun = placer();
		ContourPlacerItem.setShape(gun, BuiltInRegistries.BLOCK.getKey(ghost));
		h.setBlock(P.above(), Blocks.AIR);
		with(() -> {
			Player p = player(h, gun);
			p.getInventory().add(blanks(2));
			h.assertTrue(!ContourPlacerItem.tryPlace(h.getLevel(), p,
				InteractionHand.MAIN_HAND, top(h, P)).consumesAction()
				&& blanks(p) == 2, "placer built a banned shape");
		}, "shapes.disabled", "#create_contour:contour_shapes");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void wrenchSkipsDisabledShapes(GameTestHelper h) {
		Player p = player(h, ItemStack.EMPTY);
		with(() -> {
			h.setBlock(P, ContourRegistries.CONTOUR_SLAB.get());
			wrench(h, p);
			h.assertTrue(h.getBlockState(P)
				.is(ContourRegistries.CONTOUR_STAIRS.get()),
				"slab became " + h.getBlockState(P));
		}, "shapes.disabled", "contour_vertical_slab");
		with(() -> {
			h.setBlock(P, ContourRegistries.CONTOUR_SLAB.get());
			wrench(h, p);
			h.assertTrue(h.getBlockState(P)
				.is(ContourRegistries.CONTOUR_SLAB.get()),
				"slab became " + h.getBlockState(P));
		}, "shapes.disabled", "contour_vertical_slab, contour_stairs");
		h.succeed();
	}

	private static void wrench(GameTestHelper h, Player p) {
		var state = h.getBlockState(P);
		((ContourBlock) state.getBlock()).onWrenched(state,
			new UseOnContext(p, InteractionHand.MAIN_HAND, top(h, P)));
	}

	@GameTest(template = "test_empty")
	public void disabledPaintIsRefused(GameTestHelper h) {
		var stone = Blocks.STONE.defaultBlockState();
		var oak = Blocks.OAK_PLANKS.defaultBlockState();
		for (String entry : new String[]{"stone", "minecraft:stone",
			"minecraft:*", "*", "#minecraft:base_stone_overworld"})
			with(() -> {
				h.assertTrue(!MaterialSafety.isPaintable(stone),
					entry + " let stone through");
				h.assertTrue(MaterialSafety.isPaintable(oak)
					== !entry.endsWith("*"), entry + " and oak");
			}, "paint.disabled", entry);
		with(() -> {
			h.setBlock(P, ContourRegistries.CONTOUR_SLAB.get());
			var be = (ContourBlockEntity) h.getBlockEntity(P);
			Player p = player(h, new ItemStack(Items.STONE, 4));
			h.getBlockState(P).use(h.getLevel(), p,
				InteractionHand.MAIN_HAND, top(h, P));
			h.assertTrue(!be.hasCustomMaterial(), "painted by hand");
			h.assertTrue(!ContourTextureGunItem.setPaint(new ItemStack(
				ContourRegistries.CONTOUR_TEXTURE_GUN.get()), stone),
				"gun loaded stone");
			// offhand paint while placing: the shape stays plain
			h.setBlock(P.east(), Blocks.OAK_PLANKS);
			p = player(h, new ItemStack(ContourRegistries.CONTOUR_POST.get()));
			p.setItemInHand(InteractionHand.OFF_HAND,
				new ItemStack(Items.STONE, 4));
			h.assertTrue(useHeld(h, p, P.east()).consumesAction(), "post refused");
			h.assertTrue(!((ContourBlockEntity) h.getBlockEntity(
				P.east().above())).getMaterial().is(Blocks.STONE),
				"offhand paint went through");
			// a shape that already wears it keeps it
			be.setMaterial(stone);
			h.assertTrue(be.getMaterial().is(Blocks.STONE), "old paint lost");
		}, "paint.disabled", "stone");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void placerSettings(GameTestHelper h) {
		h.setBlock(P, Blocks.STONE);
		Player p = player(h, placer());
		p.getInventory().add(blanks(4));
		Runnable place = () -> {
			h.setBlock(P.above(), Blocks.AIR);
			ContourPlacerItem.tryPlace(h.getLevel(), p,
				InteractionHand.MAIN_HAND, top(h, P));
		};
		with(place, "placer.blanksPerShape", "3");
		h.assertTrue(blanks(p) == 1, "price 3 left " + blanks(p));
		with(place, "placer.blanksPerShape", "3");
		h.assertTrue(h.getBlockState(P.above()).isAir() && blanks(p) == 1,
			"placed without enough blanks");
		with(place, "placer.blanksPerShape", "0");
		h.assertTrue(!h.getBlockState(P.above()).isAir() && blanks(p) == 1,
			"free placing took a blank or failed");
		with(() -> {
			h.assertTrue(useHeld(h, p, P.above()) == InteractionResult.PASS
				&& !h.getBlockState(P.above()).isAir(), "reclaimed anyway");
		}, "placer.reclaimShapes", "false");
		with(() -> {
			h.assertTrue(!useHeld(h, p, P.above()).consumesAction()
				&& !h.getBlockState(P.above()).isAir(), "reclaimed while off");
			place.run();
			h.assertTrue(h.getBlockState(P.above()).isAir() && blanks(p) == 1,
				"placed while off");
		}, "placer.enabled", "false");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void textureGunOff(GameTestHelper h) {
		h.setBlock(P, ContourRegistries.CONTOUR_SLAB.get());
		var be = (ContourBlockEntity) h.getBlockEntity(P);
		var stone = Blocks.STONE.defaultBlockState();
		be.setMaterial(stone);
		Player p = player(h, new ItemStack(
			ContourRegistries.CONTOUR_TEXTURE_GUN.get()));
		with(() -> {
			ContourPlacerEvents.onRightClickBlock(new PlayerInteractEvent
				.RightClickBlock(p, InteractionHand.MAIN_HAND, h.absolutePos(P),
					top(h, P)));
			h.assertTrue(be.getMaterial().is(Blocks.STONE), "stripped while off");
			// a loaded gun in the offhand is no paint source either
			ItemStack gun = p.getMainHandItem();
			ContourTextureGunItem.setPaint(gun,
				Blocks.GOLD_BLOCK.defaultBlockState());
			p.setItemInHand(InteractionHand.OFF_HAND, gun);
			p.setItemInHand(InteractionHand.MAIN_HAND,
				new ItemStack(ContourRegistries.CONTOUR_POST.get()));
			p.getInventory().add(new ItemStack(Items.GOLD_BLOCK, 2));
			h.setBlock(P.east(), Blocks.STONE);
			useHeld(h, p, P.east());
			h.assertTrue(p.getInventory().countItem(Items.GOLD_BLOCK) == 2,
				"offhand gun painted while off");
		}, "textureGun.enabled", "false");
		h.succeed();
	}

	@GameTest(template = "test_empty", timeoutTicks = 100)
	public void buttonPressTicks(GameTestHelper h) {
		h.setBlock(P, Blocks.STONE);
		var button = ContourRegistries.CONTOUR_BUTTON.get().defaultBlockState();
		h.setBlock(P.above(), button);
		Player p = player(h, ItemStack.EMPTY);
		with(() -> h.getBlockState(P.above()).use(
			h.getLevel(), p, InteractionHand.MAIN_HAND, top(h, P.above())),
			"redstone.buttonPressTicks", "60");
		h.runAfterDelay(1, () -> h.assertTrue(h.getBlockState(P.above())
			.getValue(BlockStateProperties.POWERED), "never pressed"));
		h.runAfterDelay(45, () -> h.assertTrue(h.getBlockState(P.above())
			.getValue(BlockStateProperties.POWERED), "let go early"));
		h.runAfterDelay(70, () -> {
			h.assertTrue(!h.getBlockState(P.above())
				.getValue(BlockStateProperties.POWERED), "still pressed");
			h.succeed();
		});
	}

	@GameTest(template = "test_empty")
	public void pressurePlateTrigger(GameTestHelper h) {
		h.setBlock(P, Blocks.STONE);
		BlockPos at = P.above();
		var item = h.spawnItem(Items.STICK, at.getX() + 0.5f,
			at.getY(), at.getZ() + 0.5f);
		plate(h, item, false, "LIVING");
		plate(h, item, false, "PLAYERS");
		plate(h, item, true, "EVERYTHING");
		item.discard();
		var pig = h.spawnWithNoFreeWill(EntityType.PIG, at);
		plate(h, pig, true, "LIVING");
		plate(h, pig, false, "PLAYERS");
		pig.discard();
		h.succeed();
	}

	private static void plate(GameTestHelper h,
		net.minecraft.world.entity.Entity on, boolean pressed, String trigger) {
		BlockPos at = P.above();
		h.setBlock(at, Blocks.AIR);
		h.setBlock(at, ContourRegistries.CONTOUR_PRESSURE_PLATE.get());
		with(() -> h.getBlockState(at).entityInside(h.getLevel(),
			h.absolutePos(at), on), "redstone.pressurePlateTrigger", trigger);
		h.assertTrue(h.getBlockState(at).getValue(BlockStateProperties.POWERED)
			== pressed, on.getType() + " on a plate for " + trigger);
	}

	/** The console's way in: every subcommand, and what it writes to disk. */
	@GameTest(template = "test_empty")
	public void configCommand(GameTestHelper h) {
		try {
			h.assertTrue(run(h, 2, "config").contains("placer.enabled = true"),
				"no list");
			String said = run(h, 2, "config set placer.blanksPerShape 5");
			h.assertTrue(said.contains("from 1 to 5"), "set said: " + said);
			h.assertTrue(ContourConfig.PLACER_BLANKS.get() == 5, "not set");
			h.assertTrue(file().contains("blanksPerShape = 5"), "not saved");
			said = run(h, 2, "config");
			h.assertTrue(said.contains("placer.blanksPerShape = 5 (default 1)"),
				"change not marked: " + said);
			run(h, 2, "config add shapes.disabled contour_ghost");
			run(h, 2, "config add shapes.disabled create_contour:contour_one_way");
			h.assertTrue(file().contains("\"create_contour:contour_ghost\"")
				&& file().contains("\"create_contour:contour_one_way\""),
				"list not saved");
			run(h, 2, "config remove shapes.disabled contour_ghost");
			h.assertTrue(ContourConfig.DISABLED_SHAPES.get()
				.equals(List.of("create_contour:contour_one_way")),
				"list: " + ContourConfig.DISABLED_SHAPES.get());
			run(h, 2, "config reset placer.blanksPerShape");
			h.assertTrue(ContourConfig.PLACER_BLANKS.get() == 1, "not reset");
			// nonsense is refused and changes nothing
			for (String bad : new String[]{"set placer.blanksPerShape 65",
				"set placer.blanksPerShape x", "set placer.enabled maybe",
				"set redstone.pressurePlateTrigger CATS",
				"add shapes.disabled contour_gost", "add shapes.disabled stone",
				"add paint.disabled #nope:nope", "add paint.disabled nope:*",
				"add placer.enabled true", "set nope 1"}) {
				String before = file();
				said = run(h, 2, "config " + bad);
				h.assertTrue(!said.isEmpty() && !said.contains("changed from")
					&& before.equals(file()), bad + " said: " + said);
			}
			// not for players without the right
			run(h, 0, "config set placer.enabled false");
			h.assertTrue(ContourConfig.PLACER_ENABLED.get(), "level 0 may set");
		} finally {
			for (ConfigKeys.Key key : ConfigKeys.all())
				key.reset();
			ContourConfig.SERVER_SPEC.save();
		}
		h.succeed();
	}

	private static String file() {
		try {
			return Files.readString(ConfigSync.FILE.open().getNioPath());
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static String run(GameTestHelper h, int level, String command) {
		StringBuilder said = new StringBuilder();
		CommandSource listener = new CommandSource() {
			@Override
			public void sendSystemMessage(Component text) {
				said.append(text.getString()).append('\n');
			}

			@Override
			public boolean acceptsSuccess() {
				return true;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		CommandSourceStack source = h.getLevel().getServer()
			.createCommandSourceStack().withSource(listener)
			.withPermission(level);
		h.getLevel().getServer().getCommands()
			.performPrefixedCommand(source, "contour " + command);
		return said.toString();
	}
}
