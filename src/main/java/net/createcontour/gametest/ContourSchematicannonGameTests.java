package net.createcontour.gametest;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.schematics.SchematicExport;
import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.foundation.utility.CreatePaths;
import com.simibubi.create.infrastructure.config.AllConfigs;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.createcontour.block.ContourSlabBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

/**
 * A real schematicannon prints a saved schematic of every shape, paid for
 * from barrels that hold exactly what its checklist asks for.
 */
@net.neoforged.neoforge.gametest.GameTestHolder("create_contour")
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public class ContourSchematicannonGameTests {

	/** Clear of the terrain, the other tests and the train. */
	private static final int HEIGHT = 230;
	private static final int WIDTH = 11;
	private static final int SPARE = 2 + WIDTH;
	private static final int PRINT_EAST = 24;
	private static final String OWNER = "contour_gametest";

	private static final class Print {
		int phase;
		String result = "";
		int delay;
		SchematicannonBlockEntity cannon;
		final List<BlockPos> placed = new ArrayList<>();
		final List<Container> barrels = new ArrayList<>();
		final Map<Item, Integer> bill = new HashMap<>();
	}

	private static void check(boolean ok, String why) {
		if (!ok)
			throw new GameTestAssertException(why);
	}

	/** Shapes that share a block, each piece with its own paint. */
	private static void addShared(ServerLevel level, BlockPos at,
		List<BlockPos> placed) {
		level.setBlock(at, ContourRegistries.CONTOUR_SLAB.get()
			.defaultBlockState().setValue(ContourSlabBlock.TYPE,
				SlabType.DOUBLE), 2);
		((ContourBlockEntity) level.getBlockEntity(at))
			.setMaterial(Blocks.STONE.defaultBlockState());
		placed.add(at);
		BlockPos panels = at.south();
		level.setBlock(panels, ContourRegistries.CONTOUR_BYTE_PANEL.get()
			.defaultBlockState(), 2);
		var host = (ContourBlockEntity) level.getBlockEntity(panels);
		host.setMaterial(Blocks.DIORITE.defaultBlockState());
		int added = 0;
		for (int slot = 0; slot < 24 && added < 2; slot++)
			if (host.addOccupant(ContourBlockEntity.OccupantKind.BYTE,
				slot, (added == 0 ? Blocks.DIRT : Blocks.ANDESITE)
					.defaultBlockState(), 0))
				added++;
		check(added == 2, "no room for two more panels");
		placed.add(panels);
	}

	private static void step(GameTestHelper h, Print print, BlockPos corner) {
		ServerLevel level = h.getLevel();
		BlockPos target = corner.east(PRINT_EAST);
		BlockPos cannonAt = corner.offset(PRINT_EAST / 2 + WIDTH / 2, 0, -6);
		int rows = ContourShapeDeck.rows(WIDTH, SPARE);
		switch (print.phase) {
			case 0 -> {
				ChunkPos from = new ChunkPos(corner.offset(-2, 0, -8));
				ChunkPos to = new ChunkPos(corner.offset(
					PRINT_EAST + WIDTH + 1, 0, rows + 1));
				ChunkPos.rangeClosed(from, to).forEach(c ->
					level.setChunkForced(c.x, c.z, true));
				print.placed.addAll(ContourShapeDeck.build(level, corner,
					WIDTH, SPARE, Blocks.STONE));
				addShared(level, ContourShapeDeck.place(corner, WIDTH,
					(ContourShapeDeck.rows(WIDTH, SPARE) - 2) * WIDTH
						+ WIDTH - 1), print.placed);
				print.phase++;
			}
			case 1 -> {
				BlockPos far = corner.offset(WIDTH, 3,
					ContourShapeDeck.rows(WIDTH, SPARE));
				var saved = SchematicExport.saveSchematic(
					CreatePaths.UPLOADED_SCHEMATICS_DIR.resolve(OWNER),
					"shapes.nbt", true, level, corner.west(), far);
				check(saved != null && Files.exists(saved.file()),
					"the schematic was not saved");
				ItemStack plan = SchematicItem.create(level, "shapes.nbt",
					OWNER);
				plan.set(AllDataComponents.SCHEMATIC_ANCHOR, target.west());
				plan.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);

				level.setBlock(cannonAt, BuiltInRegistries.BLOCK.get(
					ResourceLocation.fromNamespaceAndPath("create",
						"schematicannon")).defaultBlockState(), 3);
				for (Direction side : Direction.values())
					if (side != Direction.UP) {
						level.setBlock(cannonAt.relative(side),
							Blocks.BARREL.defaultBlockState(), 3);
						print.barrels.add((Container) level.getBlockEntity(
							cannonAt.relative(side)));
					}
				print.cannon = (SchematicannonBlockEntity) level
					.getBlockEntity(cannonAt);
				print.cannon.inventory.setStackInSlot(0, plan);
				print.cannon.inventory.setStackInSlot(4,
					new ItemStack(Items.GUNPOWDER, 16));
				var delay = AllConfigs.server().schematics.schematicannonDelay;
				print.delay = delay.get();
				delay.set(1);
				print.phase++;
			}
			case 2 -> {
				check("ready".equals(print.cannon.statusMsg),
					"the cannon says " + print.cannon.statusMsg);
				var needed = print.cannon.checklist.required;
				for (Item item : needed.keySet())
					print.bill.put(item, needed.getInt(item));
				List<ItemStack> stacks = new ArrayList<>();
				print.bill.forEach((item, count) -> {
					int max = new ItemStack(item).getMaxStackSize();
					for (int left = count; left > 0; left -= max)
						stacks.add(new ItemStack(item, Math.min(left, max)));
				});
				check(stacks.size() <= print.barrels.size() * 27,
					"more items than fit");
				for (int i = 0; i < stacks.size(); i++)
					print.barrels.get(i / 27).setItem(i % 27, stacks.get(i));
				// What the green arrow in its screen does.
				print.cannon.state = SchematicannonBlockEntity.State.RUNNING;
				print.cannon.statusMsg = "running";
				print.phase++;
			}
			case 3 -> {
				check("finished".equals(print.cannon.statusMsg)
					|| "idle".equals(print.cannon.statusMsg),
					"the cannon says " + print.cannon.statusMsg + " "
						+ print.cannon.missingItem);
				check(print.cannon.flyingBlocks.isEmpty(), "still in the air");
				AllConfigs.server().schematics.schematicannonDelay
					.set(print.delay);
				print.phase++;
				print.result = compare(level, print);
			}
			default -> {
				// succeedWhen tries again after a failure, so it is kept.
				check(print.result.isEmpty(), print.result);
				return;
			}
		}
		throw new GameTestAssertException("phase " + print.phase);
	}

	/** Breaking the whole print gives back what it cost, floor aside. */
	private static void takeApart(ServerLevel level, Print print,
		List<String> wrong) {
		Map<Item, Integer> back = new HashMap<>();
		for (BlockPos at : print.placed)
			level.destroyBlock(at.east(PRINT_EAST), true);
		for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class,
			new AABB(print.cannon.getBlockPos()).inflate(40))) {
			back.merge(e.getItem().getItem(), e.getItem().getCount(),
				Integer::sum);
			e.discard();
		}
		back.merge(Items.STONE, ContourShapeDeck.rows(WIDTH, SPARE) * WIDTH,
			Integer::sum);
		for (Item item : BuiltInRegistries.ITEM) {
			int paid = print.bill.getOrDefault(item, 0);
			int got = back.getOrDefault(item, 0);
			if (paid != got)
				wrong.add(item + ": paid " + paid + ", got back " + got);
		}
	}

	private static String compare(ServerLevel level, Print print) {
		List<String> wrong = new ArrayList<>();
		for (BlockPos at : print.placed) {
			BlockPos to = at.east(PRINT_EAST);
			BlockState state = level.getBlockState(at);
			CompoundTag was = ContourShapeDeck.data(level, at);
			CompoundTag is = ContourShapeDeck.data(level, to);
			// The original was built for free, the print was paid for.
			for (CompoundTag tag : List.of(was, is)) {
				tag.remove("PaidUnits");
				for (var piece : tag.getList("Occupants", 10))
					((CompoundTag) piece).remove("Paid");
			}
			if (!level.getBlockState(to).equals(state) || !is.equals(was))
				wrong.add(state + " " + was + " became "
					+ level.getBlockState(to) + " " + is);
		}
		for (Container barrel : print.barrels)
			for (int i = 0; i < barrel.getContainerSize(); i++)
				if (!barrel.getItem(i).isEmpty())
					wrong.add("not used: " + barrel.getItem(i));
		for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class,
			new AABB(print.cannon.getBlockPos()).inflate(40)))
			wrong.add("dropped " + e.getItem());
		takeApart(level, print, wrong);
		if (print.placed.size() < 100)
			wrong.add("only " + print.placed.size() + " blocks to print");
		com.mojang.logging.LogUtils.getLogger().info(
			"[contour-cannon] {} blocks printed for {} items, {} wrong {}",
			print.placed.size(), print.bill.values().stream()
				.mapToInt(Integer::intValue).sum(), wrong.size(), wrong);
		return wrong.isEmpty() ? "" : wrong.size() + " wrong: "
			+ wrong.stream().limit(8).toList();
	}

	@GameTest(template = "test_empty", timeoutTicks = 2400)
	public void aSchematicannonPrintsEveryShape(GameTestHelper h) {
		Print print = new Print();
		BlockPos corner = h.absolutePos(new BlockPos(2, 0, 2)).atY(HEIGHT);
		h.succeedWhen(() -> step(h, print, corner));
	}
}
