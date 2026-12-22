package net.createcontour.gametest;

import java.util.ArrayList;
import java.util.List;
import net.createcontour.block.ContourBlock;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rules every shape in the catalog must obey, checked over the whole
 * registry so a new shape cannot skip them:
 *
 * - turning a structure turns the shape: the geometry of a rotated or
 *   mirrored state is the rotated or mirrored geometry (contraptions,
 *   trains, schematics, structure blocks);
 * - items are conserved: what a survival player places, by hand or with
 *   the placer, is exactly what breaking it gives back.
 */
@net.minecraftforge.gametest.GameTestHolder("create_contour")
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public class ContourCatalogAuditGameTests {

	private static final BlockPos P = new BlockPos(2, 3, 2);

	/**
	 * States per shape that no state of that shape can express after a
	 * turn. Tapered or tall-and-narrow profiles have an axis but no
	 * direction, and the vertical trim edges use a profile that is not
	 * symmetric about the corner. These are upper bounds: a shape that
	 * is not listed must turn perfectly.
	 */
	private static final java.util.Map<String, Integer> CANNOT_TURN =
		java.util.Map.ofEntries(
			java.util.Map.entry("contour_panel", 2), // stepped diagonal
			java.util.Map.entry("contour_quarter_round", 4),
			java.util.Map.entry("contour_scotia", 4),
			java.util.Map.entry("contour_ogee", 4),
			java.util.Map.entry("contour_bullnose", 4),
			java.util.Map.entry("contour_quoin", 4),
			java.util.Map.entry("contour_chain", 2),
			java.util.Map.entry("contour_baluster", 1),
			java.util.Map.entry("contour_newel", 1),
			java.util.Map.entry("contour_bollard", 1),
			java.util.Map.entry("contour_chimney", 1),
			java.util.Map.entry("contour_smokestack", 1),
			java.util.Map.entry("contour_i_beam", 1),
			java.util.Map.entry("contour_louver", 2));

	/**
	 * Shapes that stand clear of the clicked block by design, with the
	 * clicked faces (first letters: d u n s w e) where that is so:
	 * pieces centred in their cell, and floor pieces that ignore a
	 * ceiling click.
	 */
	private static final java.util.Map<String, String> STANDS_CLEAR =
		new java.util.HashMap<>();

	/** Shapes that need a floor (or a wall) and refuse the other faces. */
	private static final java.util.Map<String, String> REFUSES =
		new java.util.HashMap<>();

	static {
		for (String n : new String[]{"torus", "cog", "wheel", "cross",
			"oculus", "truss", "pilot", "panel"})
			STANDS_CLEAR.put("contour_" + n, "dunswe");
		for (String n : new String[]{"portcullis", "arrow_slit", "palisade",
			"mullion", "keystone", "lancet", "pediment", "chimney",
			"half_timber", "spandrel", "fence_gate"})
			STANDS_CLEAR.put("contour_" + n, "nswe");
		for (String n : new String[]{"buffer", "smokestack", "semaphore"})
			STANDS_CLEAR.put("contour_" + n, "dnswe");
		for (String n : new String[]{"flat_pane", "awning"})
			STANDS_CLEAR.put("contour_" + n, "du");
		for (String n : new String[]{"layers", "half_layer", "slope_layer",
			"sill", "coping", "catwalk", "arch", "handrail", "balustrade"})
			STANDS_CLEAR.put("contour_" + n, "d");
		STANDS_CLEAR.put("contour_valley", "u");
		for (String n : new String[]{"door", "iron_door", "sliding_door",
			"folding_door", "pressure_plate"})
			REFUSES.put("contour_" + n, "dnswe");
		REFUSES.put("contour_torch", "d");
		REFUSES.put("contour_ladder", "du");
	}

	private static boolean listed(java.util.Map<String, String> rule,
		Block b, Direction face) {
		return rule.getOrDefault(name(b), "")
			.indexOf(face.getName().charAt(0)) >= 0;
	}

	private static List<Block> shapes() {
		List<Block> out = new ArrayList<>();
		for (var e : ContourRegistries.BLOCKS.getEntries())
			out.add(e.get());
		return out;
	}

	private static String name(Block b) {
		return BuiltInRegistries.BLOCK.getKey(b).getPath();
	}

	private static void report(GameTestHelper h, List<String> bad) {
		if (!bad.isEmpty())
			com.mojang.logging.LogUtils.getLogger().error(
				"[contour-audit] {} problems:\n{}", bad.size(),
				String.join("\n", bad));
		h.assertTrue(bad.isEmpty(), bad.size() + " problems, first: "
			+ (bad.isEmpty() ? "" : bad.get(0)));
		h.succeed();
	}

	private interface BoxMap {
		AABB map(AABB b);
	}

	private static VoxelShape mapped(VoxelShape s, BoxMap m) {
		VoxelShape out = Shapes.empty();
		for (AABB b : s.toAabbs())
			out = Shapes.joinUnoptimized(out, Shapes.create(m.map(b)),
				BooleanOp.OR);
		return out.optimize();
	}

	private static double volume(VoxelShape s) {
		double v = 0;
		for (AABB b : s.toAabbs())
			v += b.getXsize() * b.getYsize() * b.getZsize();
		return v;
	}

	@GameTest(template = "test_empty", timeoutTicks = 2400)
	public void rotatedStateHasRotatedGeometry(GameTestHelper h) {
		transformAudit(h, s -> s.rotate(Rotation.CLOCKWISE_90),
			b -> new AABB(1 - b.maxZ, b.minY, b.minX,
				1 - b.minZ, b.maxY, b.maxX), "rotate");
	}

	@GameTest(template = "test_empty", timeoutTicks = 2400)
	public void mirroredStateHasMirroredGeometry(GameTestHelper h) {
		transformAudit(h, s -> s.mirror(Mirror.FRONT_BACK),
			b -> new AABB(1 - b.maxX, b.minY, b.minZ,
				1 - b.minX, b.maxY, b.maxZ), "mirror");
	}

	private static void transformAudit(GameTestHelper h,
		java.util.function.UnaryOperator<BlockState> op, BoxMap map,
		String what) {
		List<String> bad = new ArrayList<>();
		BlockPos air = h.absolutePos(P);
		for (Block b : shapes()) {
			int wrong = 0, total = 0;
			double worst = -1;
			BlockState first = null;
			for (BlockState s : b.getStateDefinition().getPossibleStates()) {
				if (s.hasProperty(ContourBlock.WATERLOGGED)
					&& s.getValue(ContourBlock.WATERLOGGED))
					continue;
				total++;
				VoxelShape want = mapped(s.getShape(h.getLevel(), air,
					CollisionContext.empty()), map);
				VoxelShape got = op.apply(s).getShape(h.getLevel(), air,
					CollisionContext.empty());
				if (Shapes.joinIsNotEmpty(want, got, BooleanOp.NOT_SAME)) {
					wrong++;
					double off = volume(Shapes.joinUnoptimized(want, got,
						BooleanOp.NOT_SAME)) / Math.max(1e-6, volume(want));
					if (off > worst) {
						worst = off;
						first = s;
					}
				}
			}
			if (wrong > CANNOT_TURN.getOrDefault(name(b), 0))
				bad.add(name(b) + ": " + what + " wrong for " + wrong + "/"
					+ total + " states, worst off by "
					+ Math.round(worst * 100) + "% "
					+ first.getValues() + " -> " + op.apply(first).getValues());
		}
		report(h, bad);
	}

	/**
	 * A shape placed against a block must touch that block: nothing may
	 * end up on the far side of its cell.
	 */
	@GameTest(template = "test_empty", timeoutTicks = 2400)
	public void placedShapeTouchesTheClickedBlock(GameTestHelper h) {
		List<String> bad = new ArrayList<>();
		for (Block b : shapes()) {
			if (!(b.asItem() instanceof ContourBlockItem))
				continue;
			for (Direction face : Direction.values())
				for (double[] uv : new double[][]{{0.5, 0.5}, {0.1, 0.4},
					{0.9, 0.4}, {0.4, 0.1}, {0.4, 0.9}, {0.3, 0.35}}) {
					clear(h);
					h.setBlock(P, Blocks.STONE);
					Player p = GameTestCompat.mockPlayer(h, GameType.CREATIVE);
					p.getAbilities().instabuild = true;
					p.setPos(Vec3.atCenterOf(h.absolutePos(P))
						.add(Vec3.atLowerCornerOf(face.getNormal())
							.scale(3)));
					p.lookAt(net.minecraft.commands.arguments
						.EntityAnchorArgument.Anchor.EYES,
						Vec3.atCenterOf(h.absolutePos(P)));
					ItemStack held = new ItemStack(b.asItem(), 32);
					p.setItemInHand(InteractionHand.MAIN_HAND, held);
					BlockPos t = h.absolutePos(P);
					Vec3 base = Vec3.atLowerCornerOf(t);
					Vec3 hit = switch (face.getAxis()) {
						case X -> base.add(face.getStepX() > 0 ? 1 : 0,
							uv[1], uv[0]);
						case Y -> base.add(uv[0],
							face.getStepY() > 0 ? 1 : 0, uv[1]);
						default -> base.add(uv[0], uv[1],
							face.getStepZ() > 0 ? 1 : 0);
					};
					var r = held.getItem().useOn(new UseOnContext(p,
						InteractionHand.MAIN_HAND,
						new BlockHitResult(hit, face, t, false)));
					BlockPos at = t.relative(face);
					BlockState s = h.getLevel().getBlockState(at);
					if (!r.consumesAction() || !s.is(b)) {
						if (uv[0] == 0.5 && !listed(REFUSES, b, face))
							bad.add(name(b) + " refuses " + face);
						continue;
					}
					VoxelShape v = s.getShape(h.getLevel(), at,
						CollisionContext.empty());
					Direction back = face.getOpposite();
					double gap = back.getAxisDirection()
						== Direction.AxisDirection.NEGATIVE
							? v.min(back.getAxis())
							: 1 - v.max(back.getAxis());
					if (gap > 1e-4 && !listed(STANDS_CLEAR, b, face)) {
						bad.add(name(b) + " on " + face + " at " + uv[0]
							+ "," + uv[1] + " floats " + gap * 16
							+ " px away: " + s);
						break;
					}
				}
		}
		clear(h);
		report(h, bad);
	}

	private static Player builder(GameTestHelper h, ItemStack held) {
		Player p = GameTestCompat.mockPlayer(h, GameType.SURVIVAL);
		p.setPos(Vec3.atCenterOf(h.absolutePos(P.south(2).above(3))));
		p.getInventory().clearContent();
		p.setItemInHand(InteractionHand.MAIN_HAND, held);
		return p;
	}

	private static void clear(GameTestHelper h) {
		for (BlockPos q : BlockPos.betweenClosed(P.offset(-2, -2, -2),
			P.offset(2, 3, 2)))
			h.getLevel().setBlock(h.absolutePos(q),
				Blocks.AIR.defaultBlockState(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** Blank items the shapes standing in the test cell would drop. */
	private static int standing(GameTestHelper h, Item item) {
		int n = 0;
		for (BlockPos q : BlockPos.betweenClosed(P.offset(-2, -2, -2),
			P.offset(2, 3, 2))) {
			BlockPos a = h.absolutePos(q);
			BlockState s = h.getLevel().getBlockState(a);
			if (s.isAir())
				continue;
			for (ItemStack d : Block.getDrops(s, h.getLevel(), a,
				h.getLevel().getBlockEntity(a)))
				if (d.is(item))
					n += d.getCount();
		}
		return n;
	}

	@GameTest(template = "test_empty", timeoutTicks = 2400)
	public void handPlacingConservesItems(GameTestHelper h) {
		List<String> bad = new ArrayList<>();
		for (Block b : shapes()) {
			if (!(b.asItem() instanceof ContourBlockItem))
				continue;
			for (Direction face : new Direction[]{Direction.UP,
				Direction.NORTH, Direction.DOWN}) {
				clear(h);
				h.setBlock(P, Blocks.STONE);
				ItemStack held = new ItemStack(b.asItem(), 32);
				Player p = builder(h, held);
				int had = held.getCount();
				BlockPos target = h.absolutePos(P);
				for (int click = 0; click < 4; click++) {
					Vec3 hit = Vec3.atCenterOf(target).add(
						face.getStepX() * 0.5, face.getStepY() * 0.5,
						face.getStepZ() * 0.5);
					held.getItem().useOn(new UseOnContext(p,
						InteractionHand.MAIN_HAND,
						new BlockHitResult(hit, face, target, false)));
					if (click == 0)
						target = target.relative(face);
					int spent = had - held.getCount();
					int back = standing(h, b.asItem());
					if (spent != back) {
						bad.add(name(b) + " on " + face + " click "
							+ (click + 1) + ": spent " + spent
							+ ", breaking returns " + back);
						break;
					}
					if (click == 0 && spent == 0
						&& !listed(REFUSES, b, face)) {
						bad.add(name(b) + " cannot be placed on "
							+ face + " in survival");
						break;
					}
				}
			}
		}
		clear(h);
		report(h, bad);
	}

	@GameTest(template = "test_empty", timeoutTicks = 2400)
	public void placerConservesBlanks(GameTestHelper h) {
		Item blank = ContourRegistries.CONTOUR_BLANK_ITEM.get();
		List<String> bad = new ArrayList<>();
		for (Block b : shapes()) {
			if (!(b instanceof ContourBlock)
				|| !(b.asItem() instanceof ContourBlockItem))
				continue;
			clear(h);
			h.setBlock(P, Blocks.STONE);
			h.setBlock(P.above().north(), Blocks.STONE); // for the ladder
			ItemStack gun = new ItemStack(
				ContourRegistries.CONTOUR_PLACER.get());
			ContourPlacerItem.setShape(gun,
				BuiltInRegistries.ITEM.getKey(b.asItem()));
			Player p = builder(h, gun);
			p.getInventory().add(new ItemStack(blank, 32));
			var r = ContourPlacerItem.tryPlace(h.getLevel(), p,
				InteractionHand.MAIN_HAND, h.absolutePos(P), Direction.UP);
			if (!r.consumesAction()) {
				bad.add(name(b) + ": placer cannot place it (" + r + ")");
				continue;
			}
			int left = p.getInventory().countItem(blank);
			if (left >= 32)
				bad.add(name(b) + ": placer placed it for free");
			// aim at the topmost cell of the shape (doors: the upper half)
			BlockPos top = P.above();
			if (h.getBlockState(top.above()).is(b))
				top = top.above();
			ContourPlacerItem.trySwoop(h.getLevel(), p, h.absolutePos(top));
			int back = p.getInventory().countItem(blank);
			for (BlockPos q : new BlockPos[]{P.above(), P.above(2)})
				if (!h.getBlockState(q).isAir())
					bad.add(name(b) + ": swoop left " + h.getBlockState(q));
			List<net.minecraft.world.entity.item.ItemEntity> loose =
				h.getLevel().getEntitiesOfClass(
					net.minecraft.world.entity.item.ItemEntity.class,
					new AABB(h.absolutePos(P)).inflate(4));
			if (back != 32 || !loose.isEmpty())
				bad.add(name(b) + ": 32 blanks became " + back + " with "
					+ loose.stream().map(e -> e.getItem().toString())
						.toList() + " on the ground");
			loose.forEach(net.minecraft.world.entity.Entity::discard);
		}
		clear(h);
		report(h, bad);
	}
}
