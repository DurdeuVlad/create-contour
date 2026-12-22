package net.createcontour.gametest;

import java.util.ArrayList;
import java.util.List;
import net.createcontour.block.ContourBoardBlock;
import net.createcontour.block.ContourDoorBlock;
import net.createcontour.block.ContourLadderBlock;
import net.createcontour.blockentity.ContourPaintable;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** One of every shape, painted, on a floor, as a player could build it. */
final class ContourShapeDeck {

	private ContourShapeDeck() {
	}

	/** Every shape that stands on a floor; the ladder needs a wall. */
	private static List<Block> standing() {
		List<Block> shapes = new ArrayList<>();
		for (Block b : BuiltInRegistries.BLOCK)
			if (b.asItem() instanceof ContourBlockItem
				&& !(b instanceof ContourLadderBlock))
				shapes.add(b);
		return shapes;
	}

	/** Rows needed for every shape plus {@code spare} empty places. */
	static int rows(int width, int spare) {
		return (standing().size() + spare + width - 1) / width;
	}

	/** The place after {@code index} others, on the floor at corner. */
	static BlockPos place(BlockPos corner, int width, int index) {
		return corner.offset(index % width, 1, index / width);
	}

	/**
	 * Builds the floor with its lowest corner at {@code corner} and the
	 * shapes on it, spare places last. The ladder hangs west of corner.
	 *
	 * @return where the shapes are
	 */
	static List<BlockPos> build(ServerLevel level, BlockPos corner, int width,
		int spare, Block floor) {
		List<Block> shapes = standing();
		for (int i = 0; i < rows(width, spare) * width; i++)
			level.setBlock(place(corner, width, i).below(),
				floor.defaultBlockState(), 2);
		List<BlockPos> placed = new ArrayList<>();
		for (int i = 0; i < shapes.size(); i++) {
			BlockPos at = place(corner, width, i);
			Block block = shapes.get(i);
			level.setBlock(at, block instanceof ContourBoardBlock
				? block.defaultBlockState().setValue(ContourBoardBlock.DOWN,
					true) : block.defaultBlockState(), 2);
			placed.add(at);
			if (block instanceof ContourDoorBlock) {
				level.setBlock(at.above(), block.defaultBlockState()
					.setValue(ContourDoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
				placed.add(at.above());
			}
		}
		BlockPos side = corner.west();
		level.setBlock(side, ContourRegistries.CONTOUR_LADDER.get()
			.defaultBlockState().setValue(ContourLadderBlock.FACING,
				Direction.EAST), 2);
		placed.add(side);
		for (BlockPos at : placed)
			if (level.getBlockEntity(at) instanceof ContourPaintable be)
				be.setMaterial(Blocks.OAK_PLANKS.defaultBlockState());
		// As when a player places them: the block tells its data its facing.
		for (BlockPos at : List.copyOf(placed)) {
			BlockState state = level.getBlockState(at);
			if (!state.hasProperty(ContourDoorBlock.HALF)
				|| state.getValue(ContourDoorBlock.HALF)
					== DoubleBlockHalf.LOWER)
				state.getBlock().setPlacedBy(level, at, state, null,
					ItemStack.EMPTY);
		}
		// Fences, walls and panes meet their neighbours first.
		for (BlockPos at : placed)
			level.setBlock(at, Block.updateFromNeighbourShapes(
				level.getBlockState(at), level, at), 2 | 16);
		return placed;
	}

	/** What a block is and holds, without what belongs to its position. */
	static CompoundTag data(ServerLevel level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		CompoundTag tag = be == null ? new CompoundTag()
			: be.saveWithFullMetadata(level.registryAccess());
		for (String key : List.of("x", "y", "z", "NeedsSpeedUpdate"))
			tag.remove(key);
		return tag;
	}

	static String describe(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state + " " + data(level, pos);
	}
}
