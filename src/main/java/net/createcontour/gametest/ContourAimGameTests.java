package net.createcontour.gametest;

import java.util.function.Consumer;
import net.createcontour.block.ContourBoardBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.config.ContourConfig;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Filling a shared block the way a player aims: a line from the eye picks
 * the surface, so the free part of the block is reached through whatever
 * floor or wall shows behind it.
 */
@net.neoforged.neoforge.gametest.GameTestHolder("create_contour")
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public class ContourAimGameTests {

	private static final BlockPos P = new BlockPos(2, 3, 2);

	private static Player builder(GameTestHelper h, Item held, int count) {
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held, count));
		return p;
	}

	/** Looks from one point of the cell towards another and right-clicks. */
	private static boolean aim(GameTestHelper h, Player p, Vec3 eye,
		Vec3 target) {
		Vec3 cell = Vec3.atLowerCornerOf(h.absolutePos(P));
		Vec3 from = cell.add(eye);
		Vec3 to = from.add(target.subtract(eye).scale(2));
		BlockHitResult hit = h.getLevel().clip(new ClipContext(from, to,
			ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
			CollisionContext.empty()));
		h.assertTrue(hit.getType() == HitResult.Type.BLOCK, "aimed at nothing");
		return CommonHooks.onPlaceItemIntoWorld(new UseOnContext(h.getLevel(),
			p, InteractionHand.MAIN_HAND,
			p.getItemInHand(InteractionHand.MAIN_HAND), hit)).consumesAction();
	}

	private static boolean aimDown(GameTestHelper h, Player p, double x,
		double z) {
		return aim(h, p, new Vec3(x, 1.9, z), new Vec3(x, 0, z));
	}

	private static ContourBlockEntity cell(GameTestHelper h) {
		return (ContourBlockEntity) h.getLevel()
			.getBlockEntity(h.absolutePos(P));
	}

	private static int held(Player p) {
		return p.getItemInHand(InteractionHand.MAIN_HAND).getCount();
	}

	private static void floor(GameTestHelper h) {
		h.setBlock(P.below(), Blocks.STONE);
	}

	/** Four bytes on the floor, then four on top of them. */
	@GameTest(template = "test_empty")
	public void bytesFillABlockFromAbove(GameTestHelper h) {
		floor(h);
		Player p = builder(h, ContourRegistries.CONTOUR_BYTE_ITEM.get(), 9);
		int placed = 0;
		for (int layer = 0; layer < 2; layer++)
			for (double x : new double[]{0.25, 0.75})
				for (double z : new double[]{0.25, 0.75}) {
					h.assertTrue(aimDown(h, p, x, z), "byte " + (placed + 1)
						+ " refused at " + x + ", " + z);
					placed++;
					h.assertTrue(cell(h).occupiedOctants().size() == placed
						&& held(p) == 9 - placed, "byte " + placed
							+ " missed the block: "
							+ cell(h).occupiedOctants());
				}
		h.assertBlockPresent(Blocks.AIR, P.above());
		h.assertTrue(aimDown(h, p, 0.25, 0.25)
			&& h.getBlockState(P.above())
				.is(ContourRegistries.CONTOUR_BYTE.get()),
			"the ninth byte belongs in the block above");
		h.succeed();
	}

	/** Against a wall and under a ceiling the free part is found too. */
	@GameTest(template = "test_empty")
	public void bytesFillABlockFromWallAndCeiling(GameTestHelper h) {
		Item item = ContourRegistries.CONTOUR_BYTE_ITEM.get();
		for (Direction back : Direction.values()) {
			h.setBlock(P, Blocks.AIR);
			BlockPos wall = P.relative(back);
			h.setBlock(wall, Blocks.STONE);
			Player p = builder(h, item, 8);
			Vec3 out = Vec3.atLowerCornerOf(back.getNormal()).scale(-1);
			int placed = 0;
			for (int layer = 0; layer < 2; layer++)
				for (double u : new double[]{0.25, 0.75})
					for (double v : new double[]{0.25, 0.75}) {
						Vec3 spot = switch (back.getAxis()) {
							case X -> new Vec3(0.5, u, v);
							case Y -> new Vec3(u, 0.5, v);
							default -> new Vec3(u, v, 0.5);
						};
						h.assertTrue(aim(h, p, spot.add(out.scale(0.9)), spot)
							&& cell(h).occupiedOctants().size() == ++placed,
							back + ": byte " + placed + " missed the block");
					}
			h.setBlock(wall, Blocks.AIR);
		}
		h.succeed();
	}

	/** Thin pieces lie on the surface that was aimed at. */
	@GameTest(template = "test_empty")
	public void thinPiecesLieOnTheSurfaceAimedAt(GameTestHelper h) {
		floor(h);
		h.setBlock(P.north(), Blocks.STONE);
		Player p = builder(h, ContourRegistries.CONTOUR_BYTE_PANEL_ITEM.get(), 4);
		for (double x : new double[]{0.25, 0.75})
			for (double z : new double[]{0.25, 0.75})
				h.assertTrue(aimDown(h, p, x, z), "byte panel refused");
		h.assertTrue(cell(h).occupiedPanelSlots().equals(
			java.util.Set.of(0, 1, 2, 3)),
			"byte panels left the floor: " + cell(h).occupiedPanelSlots());

		h.setBlock(P, Blocks.AIR);
		p = builder(h, ContourRegistries.CONTOUR_HALF_PANEL_ITEM.get(), 2);
		h.assertTrue(aimDown(h, p, 0.2, 0.5) && aimDown(h, p, 0.8, 0.5),
			"half panel refused");
		h.assertTrue(cell(h).occupiedPanelSlots().equals(
			java.util.Set.of(0, 1, 2, 3)),
			"half panels left the floor: " + cell(h).occupiedPanelSlots());

		Vec3 eye = new Vec3(0.5, 0.6, 1.9), wall = new Vec3(0.5, 0.6, 0);
		h.setBlock(P, Blocks.AIR);
		p = builder(h, ContourRegistries.CONTOUR_BOARD_ITEM.get(), 2);
		h.assertTrue(aimDown(h, p, 0.5, 0.5) && aim(h, p, eye, wall),
			"board refused");
		h.assertTrue(ContourBoardBlock.facePresent(h.getBlockState(P),
				Direction.DOWN)
			&& ContourBoardBlock.facePresent(h.getBlockState(P),
				Direction.NORTH)
			&& ContourBoardBlock.faceCount(h.getBlockState(P)) == 2
			&& cell(h).getBoardOccupants().size() == 2,
			"boards must cover floor and wall: " + h.getBlockState(P));

		h.setBlock(P, Blocks.AIR);
		p = builder(h, ContourRegistries.CONTOUR_FLAT_PANE_ITEM.get(), 2);
		h.assertTrue(aimDown(h, p, 0.5, 0.5)
			&& aim(h, p, new Vec3(0.5, 0.8, 1.9), new Vec3(0.5, 0.8, 0)),
			"pane refused");
		h.assertTrue(cell(h).occupiedPaneAxes().size() == 2,
			"second pane missed the block: " + cell(h).occupiedPaneAxes());
		h.succeed();
	}

	/** Paint comes from the surface aimed at and is paid like any other. */
	@GameTest(template = "test_empty")
	public void pieceAimedAtTheFloorIsPaidOnce(GameTestHelper h) {
		boolean was = ContourConfig.consumeMaterial();
		try {
			ContourConfig.CONSUME_MATERIAL.set(true);
			floor(h);
			Player p = builder(h, ContourRegistries.CONTOUR_BYTE_ITEM.get(), 2);
			p.getInventory().add(new ItemStack(Items.STONE, 5));
			aimDown(h, p, 0.25, 0.25);
			aimDown(h, p, 0.75, 0.75);
			var extra = cell(h).getByteOccupants();
			h.assertTrue(extra.size() == 1
				&& extra.get(0).material().is(Blocks.STONE)
				&& extra.get(0).paid() == 1
				&& p.getInventory().countItem(Items.STONE) == 3,
				"wrong paint or price: " + extra + ", stone left "
					+ p.getInventory().countItem(Items.STONE));
			h.succeed();
		} finally {
			ContourConfig.CONSUME_MATERIAL.set(was);
		}
	}

	private static void refused(GameTestHelper h, Item item, String why) {
		Player p = builder(h, item, 1);
		boolean took = aimDown(h, p, 0.75, 0.75);
		h.assertTrue(!took && held(p) == 1
			&& cell(h).getOccupants().isEmpty(), why);
	}

	/** No room, someone standing there, or a land claim: nothing is lost. */
	@GameTest(template = "test_empty")
	public void refusedPieceStaysInHand(GameTestHelper h) {
		floor(h);
		Item bytes = ContourRegistries.CONTOUR_BYTE_ITEM.get();
		aimDown(h, builder(h, bytes, 1), 0.25, 0.25);
		refused(h, ContourRegistries.CONTOUR_PANEL_ITEM.get(),
			"a full panel does not fit under a byte");

		Consumer<BlockEvent.EntityPlaceEvent> claim = e -> {
			if (e.getPos().equals(h.absolutePos(P)))
				e.setCanceled(true);
		};
		NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class,
			claim);
		try {
			refused(h, bytes, "a claim mod must be able to refuse a byte");
		} finally {
			NeoForge.EVENT_BUS.unregister(claim);
		}

		var pig = h.spawnWithNoFreeWill(EntityType.PIG,
			new Vec3(P.getX() + 0.75, P.getY(), P.getZ() + 0.75));
		refused(h, bytes, "a byte must not be placed into a pig");
		pig.discard();
		h.assertTrue(aimDown(h, builder(h, bytes, 1), 0.75, 0.75)
			&& cell(h).getByteOccupants().size() == 1, "the free quarter "
				+ "must take the byte again");
		h.succeed();
	}
}
