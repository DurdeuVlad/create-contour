package net.createcontour.gametest;

import java.util.ArrayList;
import java.util.List;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.createcontour.block.ContourBoardBlock;
import net.createcontour.block.ContourDoorBlock;
import net.createcontour.item.ContourBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/** Every shape rides a real mechanical bearing and comes back whole. */
@net.neoforged.neoforge.gametest.GameTestHolder("create_contour")
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public class ContourContraptionGameTests {

	private static final BlockPos BEARING = new BlockPos(2, 2, 2);
	private static final BlockPos SHAPE = new BlockPos(2, 4, 2);

	/** Slime under and around the shape, so every mount has its support. */
	private static void buildCradle(GameTestHelper h) {
		for (int x = 1; x <= 3; x++)
			for (int z = 1; z <= 3; z++)
				for (int y = 3; y <= 4; y++)
					h.setBlock(new BlockPos(x, y, z), Blocks.SLIME_BLOCK);
		Block bearing = BuiltInRegistries.BLOCK.get(ResourceLocation
			.fromNamespaceAndPath("create", "mechanical_bearing"));
		h.setBlock(BEARING, bearing.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
	}

	private static CompoundTag saved(ServerLevel level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		return be == null ? null
			: be.saveWithFullMetadata(level.registryAccess());
	}

	private static BlockState quarter(BlockState state) {
		return state.rotate(Rotation.CLOCKWISE_90);
	}

	@GameTest(template = "test_empty")
	public void turnsAddUp(GameTestHelper h) {
		List<String> wrong = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK)
			if (block.asItem() instanceof ContourBlockItem)
				for (BlockState s : block.getStateDefinition()
					.getPossibleStates())
					// A gutter opening along its own channel cannot be
					// placed; turning such a state repairs it.
					if (!(s.hasProperty(BlockStateProperties.AXIS)
						&& s.hasProperty(BlockStateProperties.FACING)
						&& s.getValue(BlockStateProperties.FACING).getAxis()
							== s.getValue(BlockStateProperties.AXIS))
						&& (s.mirror(Mirror.NONE) != s
							|| s.rotate(Rotation.NONE) != s
							|| s.rotate(Rotation.CLOCKWISE_180)
								!= quarter(quarter(s))
							|| s.rotate(Rotation.COUNTERCLOCKWISE_90)
								!= quarter(quarter(quarter(s)))))
						wrong.add(s.toString());
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream()
			.limit(12).toList());
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void everyShapeRidesABearing(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos at = h.absolutePos(SHAPE);
		List<String> wrong = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!(block.asItem() instanceof ContourBlockItem))
				continue;
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			buildCradle(h);
			// A board without a sheet never exists in a world.
			h.setBlock(SHAPE, block instanceof ContourBoardBlock
				? block.defaultBlockState().setValue(ContourBoardBlock.DOWN,
					true) : block.defaultBlockState());
			if (block instanceof ContourDoorBlock)
				h.setBlock(SHAPE.above(), block.defaultBlockState()
					.setValue(ContourDoorBlock.HALF, DoubleBlockHalf.UPPER));
			if (level.getBlockEntity(at)
				instanceof net.createcontour.blockentity.ContourPaintable be)
				be.setMaterial(Blocks.OAK_PLANKS.defaultBlockState());
			// Fences, walls and panes meet their neighbours first.
			level.setBlock(at, Block.updateFromNeighbourShapes(
				level.getBlockState(at), level, at), 2 | 16);
			BlockState before = level.getBlockState(at);
			CompoundTag data = saved(level, at);

			var bearing = (MechanicalBearingBlockEntity) level
				.getBlockEntity(h.absolutePos(BEARING));
			bearing.assemble();
			if (!level.getBlockState(at).isAir())
				wrong.add(name + " stayed behind");
			bearing.disassemble();
			if (!level.getBlockState(at).equals(before))
				wrong.add(name + " went as " + before + " and came back as "
					+ level.getBlockState(at));
			else if (!java.util.Objects.equals(saved(level, at), data))
				wrong.add(name + " data " + data + " became "
					+ saved(level, at));
			AABB area = new AABB(at).inflate(3);
			for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class,
				area)) {
				wrong.add(name + " dropped " + e.getItem());
				e.discard();
			}
			level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), 2 | 16);
			level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
		}
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream()
			.limit(12).toList());
		h.succeed();
	}

	/** The same calls the schematicannon makes for each block it prints. */
	@GameTest(template = "test_empty")
	public void everyShapePrintsFromASchematic(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos from = h.absolutePos(new BlockPos(1, 3, 2));
		BlockPos to = h.absolutePos(new BlockPos(3, 3, 2));
		List<String> wrong = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!(block.asItem() instanceof ContourBlockItem))
				continue;
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			for (BlockPos p : List.of(from, to))
				for (Direction d : Direction.values())
					level.setBlock(p.relative(d),
						Blocks.STONE.defaultBlockState(), 2 | 16);
			level.setBlock(from, block.defaultBlockState(), 2 | 16);
			var source = (net.createcontour.blockentity.ContourPaintable) level
				.getBlockEntity(from);
			source.setMaterial(Blocks.OAK_PLANKS.defaultBlockState());
			BlockState state = level.getBlockState(from);
			BlockHelper.placeSchematicBlock(level, state, to, ItemStack.EMPTY,
				BlockHelper.prepareBlockEntityData(level, state,
					level.getBlockEntity(from)));
			if (!level.getBlockState(to).is(block))
				wrong.add(name + " printed as " + level.getBlockState(to));
			else if (!(level.getBlockEntity(to)
				instanceof net.createcontour.blockentity.ContourPaintable be)
				|| !be.getMaterial().is(Blocks.OAK_PLANKS))
				wrong.add(name + " lost its paint");
			for (BlockPos p : List.of(from, to))
				level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
		}
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream()
			.limit(12).toList());
		h.succeed();
	}
}
