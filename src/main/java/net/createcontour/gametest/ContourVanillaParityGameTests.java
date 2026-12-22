package net.createcontour.gametest;

import java.util.List;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import net.createcontour.block.ContourDoorBlock;
import net.createcontour.block.ContourFenceGateBlock;
import net.createcontour.block.ContourLadderBlock;
import net.createcontour.block.ContourSwitchBlock;
import net.createcontour.block.ContourTorchBlock;
import net.createcontour.block.ContourTrapdoorBlock;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;

/**
 * Shapes named after a vanilla block have to behave like it: in redstone,
 * when their support goes, to mobs, to neighbours and to contraptions.
 */
@net.minecraftforge.gametest.GameTestHolder("create_contour")
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public class ContourVanillaParityGameTests {

	private static final BlockPos P = new BlockPos(2, 3, 2);

	private static void click(GameTestHelper h, BlockPos at, ItemStack held) {
		click(h, at, held, 0);
	}

	private static void click(GameTestHelper h, BlockPos at, ItemStack held,
		float yaw) {
		Player p = GameTestCompat.mockPlayer(h, GameType.SURVIVAL);
		p.setYRot(yaw);
		p.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos a = h.absolutePos(at);
		net.createcontour.compat.ItemUseTarget.useItemOn(h.getBlockState(at),
			held, h.getLevel(), p,
			InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(a), Direction.UP, a, false));
	}

	private static void lampIs(GameTestHelper h, BlockPos at, boolean lit,
		String why) {
		h.assertTrue(h.getBlockState(at).getValue(RedstoneLampBlock.LIT) == lit,
			why);
	}

	/** Stone at P.below(), a lamp under it: only strong power reaches it. */
	private static BlockPos lampUnderFloor(GameTestHelper h) {
		h.setBlock(P.below(), Blocks.STONE);
		h.setBlock(P.below(2), Blocks.REDSTONE_LAMP);
		return P.below(2);
	}

	@GameTest(template = "test_empty")
	public void leverPowersThroughItsBlock(GameTestHelper h) {
		BlockPos lamp = lampUnderFloor(h);
		h.setBlock(P, ContourRegistries.CONTOUR_LEVER.get()
			.defaultBlockState());
		click(h, P, ItemStack.EMPTY);
		lampIs(h, lamp, true, "lever on: lamp behind the block stays dark");
		click(h, P, ItemStack.EMPTY);
		h.succeedWhen(() -> lampIs(h, lamp, false, "lever off: lamp stays lit"));
	}

	@GameTest(template = "test_empty")
	public void wallLeverPowersThroughItsWall(GameTestHelper h) {
		h.setBlock(P.north(), Blocks.STONE);
		h.setBlock(P.north(2), Blocks.REDSTONE_LAMP);
		h.setBlock(P, ContourRegistries.CONTOUR_LEVER.get()
			.defaultBlockState()
			.setValue(ContourSwitchBlock.FACE, AttachFace.WALL)
			.setValue(ContourSwitchBlock.FACING, Direction.NORTH));
		click(h, P, ItemStack.EMPTY);
		lampIs(h, P.north(2), true, "lamp behind the wall stays dark");
		h.setBlock(P, Blocks.AIR);
		h.succeedWhen(() -> lampIs(h, P.north(2), false,
			"lamp stays lit after the lever is gone"));
	}

	@GameTest(template = "test_empty")
	public void buttonPulsesThroughItsBlock(GameTestHelper h) {
		BlockPos lamp = lampUnderFloor(h);
		h.setBlock(P, ContourRegistries.CONTOUR_BUTTON.get()
			.defaultBlockState());
		click(h, P, ItemStack.EMPTY);
		lampIs(h, lamp, true, "button did not reach the lamp");
		h.succeedWhen(() -> lampIs(h, lamp, false, "button never let go"));
	}

	@GameTest(template = "test_empty")
	public void platePowersThroughTheFloor(GameTestHelper h) {
		BlockPos lamp = lampUnderFloor(h);
		h.setBlock(P, ContourRegistries.CONTOUR_PRESSURE_PLATE.get()
			.defaultBlockState());
		h.spawnWithNoFreeWill(EntityType.PIG, P);
		h.succeedWhen(() -> lampIs(h, lamp, true, "plate did not reach the lamp"));
	}

	@GameTest(template = "test_empty")
	public void plateIgnoresItemsAndNeighbours(GameTestHelper h) {
		BlockPos lamp = lampUnderFloor(h);
		h.setBlock(P, ContourRegistries.CONTOUR_PRESSURE_PLATE.get()
			.defaultBlockState());
		h.spawnItem(Items.STONE, P.getX() + 0.5f, P.getY(), P.getZ() + 0.5f);
		// a mob on a shelf right above the plate does not press it
		h.setBlock(P.above(), Blocks.OAK_TRAPDOOR);
		h.spawnWithNoFreeWill(EntityType.CHICKEN,
			Vec3.atBottomCenterOf(P.above()).add(0, 0.25, 0));
		h.runAfterDelay(30, () -> {
			lampIs(h, lamp, false, "plate pressed by an item or by a mob above");
			h.succeed();
		});
	}

	@GameTest(template = "test_empty")
	public void mountedShapesFallWithTheirSupport(GameTestHelper h) {
		record Case(Block block, BlockState state, Direction mount) {
		}
		Block lever = ContourRegistries.CONTOUR_LEVER.get();
		Block button = ContourRegistries.CONTOUR_BUTTON.get();
		Block torch = ContourRegistries.CONTOUR_TORCH.get();
		Block ladder = ContourRegistries.CONTOUR_LADDER.get();
		Block plate = ContourRegistries.CONTOUR_PRESSURE_PLATE.get();
		for (Case c : List.of(
			new Case(lever, lever.defaultBlockState(), Direction.DOWN),
			new Case(button, button.defaultBlockState()
				.setValue(ContourSwitchBlock.FACE, AttachFace.CEILING),
				Direction.UP),
			new Case(torch, torch.defaultBlockState()
				.setValue(ContourTorchBlock.FACING, Direction.EAST),
				Direction.EAST),
			new Case(ladder, ladder.defaultBlockState()
				.setValue(ContourLadderBlock.FACING, Direction.WEST),
				Direction.WEST),
			new Case(plate, plate.defaultBlockState(), Direction.DOWN))) {
			h.setBlock(P.relative(c.mount), Blocks.STONE);
			h.setBlock(P, c.state);
			h.assertTrue(h.getBlockState(P).is(c.block),
				c.block + " did not hold on its support");
			// losing some other neighbour changes nothing
			h.setBlock(P.relative(c.mount.getOpposite()), Blocks.STONE);
			h.setBlock(P.relative(c.mount.getOpposite()), Blocks.AIR);
			h.assertTrue(h.getBlockState(P).is(c.block),
				c.block + " fell although its support stands");
			h.setBlock(P.relative(c.mount), Blocks.AIR);
			h.assertTrue(h.getBlockState(P).isAir(),
				c.block + " floats without support");
			var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(h.absolutePos(P)).inflate(1.5));
			h.assertTrue(drops.size() == 1
					&& drops.get(0).getItem().is(c.block.asItem()),
				c.block + " dropped " + drops);
			drops.forEach(net.minecraft.world.entity.Entity::discard);
		}
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void gateMovesOnlyWhenItShould(GameTestHelper h) {
		h.setBlock(P, ContourRegistries.CONTOUR_FENCE_GATE.get()
			.defaultBlockState()
			.setValue(ContourFenceGateBlock.FACING, Direction.NORTH));
		click(h, P, ItemStack.EMPTY); // yaw 0 looks south, against FACING
		BlockState s = h.getBlockState(P);
		h.assertTrue(s.getValue(ContourFenceGateBlock.OPEN)
				&& s.getValue(ContourFenceGateBlock.FACING) == Direction.SOUTH,
			"gate did not swing away from the player: " + s);
		h.setBlock(P.above(), Blocks.STONE);
		h.setBlock(P.above(), Blocks.AIR);
		h.assertTrue(h.getBlockState(P).getValue(ContourFenceGateBlock.OPEN),
			"an unrelated neighbour change slammed the gate");
		h.setBlock(P.below(), Blocks.REDSTONE_BLOCK);
		h.setBlock(P.below(), Blocks.AIR);
		h.assertTrue(!h.getBlockState(P).getValue(ContourFenceGateBlock.OPEN),
			"losing power did not close the gate");
		h.setBlock(P.below(), Blocks.REDSTONE_BLOCK);
		h.assertTrue(h.getBlockState(P).getValue(ContourFenceGateBlock.OPEN),
			"power did not open the gate");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void nothingJumpsAFence(GameTestHelper h) {
		for (Block b : new Block[]{ContourRegistries.CONTOUR_FENCE.get(),
			ContourRegistries.CONTOUR_WALL.get(),
			ContourRegistries.CONTOUR_FENCE_GATE.get()}) {
			h.setBlock(P, b);
			var c = h.getBlockState(P).getCollisionShape(h.getLevel(),
				h.absolutePos(P));
			h.assertTrue(c.max(Direction.Axis.Y) == 1.5,
				b + " is only " + c.max(Direction.Axis.Y) + " high");
		}
		h.setBlock(P, ContourRegistries.CONTOUR_FENCE_GATE.get()
			.defaultBlockState().setValue(ContourFenceGateBlock.OPEN, true));
		h.assertTrue(h.getBlockState(P).getCollisionShape(h.getLevel(),
			h.absolutePos(P)).isEmpty(), "an open gate still blocks");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void vanillaFencesAndWallsJoin(GameTestHelper h) {
		h.setBlock(P, ContourRegistries.CONTOUR_FENCE.get());
		h.setBlock(P.east(), Blocks.OAK_FENCE);
		// setBlock does not run placement rules, so nudge both sides
		h.setBlock(P.west(), Blocks.OAK_FENCE);
		h.getLevel().updateNeighborsAt(h.absolutePos(P), Blocks.STONE);
		BlockState oak = Block.updateFromNeighbourShapes(
			h.getBlockState(P.east()), h.getLevel(), h.absolutePos(P.east()));
		h.assertTrue(oak.getValue(FenceBlock.WEST),
			"oak fence ignores the Contour fence");
		BlockState ours = Block.updateFromNeighbourShapes(
			h.getBlockState(P), h.getLevel(), h.absolutePos(P));
		h.assertTrue(ours.getValue(net.createcontour.block
				.ContourConnectiveBlock.EAST),
			"Contour fence ignores the oak fence");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void mobsPathAroundShapes(GameTestHelper h) {
		for (Block b : new Block[]{ContourRegistries.CONTOUR_SLAB.get(),
			ContourRegistries.CONTOUR_FENCE.get(),
			ContourRegistries.CONTOUR_PANEL.get(),
			ContourRegistries.CONTOUR_DOOR.get(),
			ContourRegistries.CONTOUR_FENCE_GATE.get()})
			h.assertTrue(!b.defaultBlockState()
				.isPathfindable(h.getLevel(), h.absolutePos(P),
				PathComputationType.LAND),
				"mobs would walk into " + b);
		for (BlockState s : new BlockState[]{
			ContourRegistries.CONTOUR_LAYERS.get().defaultBlockState(),
			ContourRegistries.CONTOUR_PRESSURE_PLATE.get().defaultBlockState(),
			ContourRegistries.CONTOUR_GHOST.get().defaultBlockState(),
			ContourRegistries.CONTOUR_DOOR.get().defaultBlockState()
				.setValue(ContourDoorBlock.OPEN, true)})
			h.assertTrue(s.isPathfindable(h.getLevel(), h.absolutePos(P),
				PathComputationType.LAND),
				"mobs would refuse to cross " + s);
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void doorsAndGatesAreHeard(GameTestHelper h) {
		int[] heard = {0};
		BlockPos at = h.absolutePos(P);
		java.util.function.Consumer<PlayLevelSoundEvent.AtPosition> ear = e -> {
			if (BlockPos.containing(e.getPosition()).equals(at)
				&& e.getSound() != null
				&& e.getSound().value().getLocation().getPath()
					.matches(".*(door|gate)\\.(open|close)"))
				heard[0]++;
		};
		MinecraftForge.EVENT_BUS.addListener(
			net.minecraftforge.eventbus.api.EventPriority.NORMAL, false,
			PlayLevelSoundEvent.AtPosition.class, ear);
		try {
			h.setBlock(P.below(), Blocks.STONE);
			for (BlockState s : new BlockState[]{
				ContourRegistries.CONTOUR_FENCE_GATE.get().defaultBlockState(),
				ContourRegistries.CONTOUR_TRAPDOOR.get().defaultBlockState(),
				ContourRegistries.CONTOUR_DOOR.get().defaultBlockState()}) {
				h.setBlock(P, s);
				if (s.hasProperty(ContourDoorBlock.HALF)
					&& s.getBlock() instanceof ContourDoorBlock)
					h.setBlock(P.above(), s.setValue(ContourDoorBlock.HALF,
						DoubleBlockHalf.UPPER));
				heard[0] = 0;
				click(h, P, ItemStack.EMPTY);
				click(h, P, ItemStack.EMPTY);
				h.assertTrue(heard[0] == 2,
					s.getBlock() + " made " + heard[0] + " of 2 sounds");
			}
		} finally {
			MinecraftForge.EVENT_BUS.unregister(ear);
		}
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void openTrapdoorExtendsALadder(GameTestHelper h) {
		h.setBlock(P.north(), Blocks.STONE);
		h.setBlock(P, ContourRegistries.CONTOUR_LADDER.get()
			.defaultBlockState()
			.setValue(ContourLadderBlock.FACING, Direction.NORTH));
		BlockState trap = ContourRegistries.CONTOUR_TRAPDOOR.get()
			.defaultBlockState().setValue(ContourTrapdoorBlock.OPEN, true);
		BlockPos up = h.absolutePos(P.above());
		var pig = h.spawnWithNoFreeWill(EntityType.PIG, P.above());
		h.assertTrue(trap.setValue(ContourTrapdoorBlock.FACING, Direction.NORTH)
			.isLadder(h.getLevel(), up, pig), "trapdoor over ladder not climbable");
		h.assertTrue(!trap.setValue(ContourTrapdoorBlock.FACING, Direction.EAST)
			.isLadder(h.getLevel(), up, pig), "trapdoor beside ladder climbable");
		pig.discard();
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void contraptionsKnowMountedShapes(GameTestHelper h) {
		var level = h.getLevel();
		BlockPos at = h.absolutePos(P);
		for (Block b : new Block[]{ContourRegistries.CONTOUR_LEVER.get(),
			ContourRegistries.CONTOUR_BUTTON.get(),
			ContourRegistries.CONTOUR_TORCH.get(),
			ContourRegistries.CONTOUR_LADDER.get(),
			ContourRegistries.CONTOUR_PRESSURE_PLATE.get()})
			h.assertTrue(BlockMovementChecks.isBrittle(b.defaultBlockState()),
				b + " would be ripped off when a contraption assembles");
		BlockState torch = ContourRegistries.CONTOUR_TORCH.get()
			.defaultBlockState();
		h.assertTrue(BlockMovementChecks.isBlockAttachedTowards(torch, level,
			at, Direction.DOWN), "torch does not follow its floor");
		h.assertTrue(!BlockMovementChecks.isBlockAttachedTowards(torch, level,
			at, Direction.NORTH), "torch drags its neighbour along");
		BlockState door = ContourRegistries.CONTOUR_DOOR.get()
			.defaultBlockState();
		h.assertTrue(BlockMovementChecks.isBlockAttachedTowards(door, level,
			at, Direction.UP), "door halves can be torn apart");
		h.assertTrue(BlockMovementChecks.isMovementNecessary(
			ContourRegistries.CONTOUR_GHOST.get().defaultBlockState(), level, at),
			"ghost blocks are left behind");
		for (Block b : new Block[]{ContourRegistries.CONTOUR_LEVER.get(),
			ContourRegistries.CONTOUR_DOOR.get(),
			ContourRegistries.CONTOUR_SLIDING_DOOR.get(),
			ContourRegistries.CONTOUR_FOLDING_DOOR.get(),
			ContourRegistries.CONTOUR_TRAPDOOR.get(),
			ContourRegistries.CONTOUR_FENCE_GATE.get()})
			h.assertTrue(MovingInteractionBehaviour.REGISTRY
				.get(b.defaultBlockState()) != null,
				b + " cannot be used on a moving contraption");
		h.assertTrue(ContourRegistries.CONTOUR_FENCE.get().defaultBlockState()
			.is(BlockTags.FENCES), "Contour fence is not a fence to other mods");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void glowingShapesLightTheWorld(GameTestHelper h) {
		var level = h.getLevel();
		BlockPos at = h.absolutePos(P);
		h.setBlock(P.below(), Blocks.STONE);
		h.setBlock(P, ContourRegistries.CONTOUR_TORCH.get());
		h.assertTrue(h.getBlockState(P).getLightEmission(level, at) == 14,
			"torch is dark");
		h.setBlock(P, ContourRegistries.CONTOUR_LAMP.get());
		h.setBlock(P.below(), Blocks.REDSTONE_BLOCK);
		h.assertTrue(h.getBlockState(P).getLightEmission(level, at) == 15,
			"powered lamp is dark");
		h.setBlock(P, ContourRegistries.CONTOUR_SLAB.get());
		var be = (net.createcontour.blockentity.ContourBlockEntity)
			level.getBlockEntity(at);
		be.applyPayload(Blocks.GLOWSTONE.defaultBlockState(), 0,
			Direction.NORTH, false);
		h.assertTrue(h.getBlockState(P).getLightEmission(level, at) == 15,
			"glowstone paint is dark");
		h.setBlock(P, Blocks.AIR);
		h.setBlock(P, ContourRegistries.CONTOUR_SLAB.get());
		h.assertTrue(h.getBlockState(P).getLightEmission(level, at) == 0,
			"an unpainted slab glows from what stood here before");
		h.succeed();
	}
}
