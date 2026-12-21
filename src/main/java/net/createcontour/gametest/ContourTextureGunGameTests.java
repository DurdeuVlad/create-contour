package net.createcontour.gametest;

import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.config.ContourConfig;
import net.createcontour.item.ContourTextureGunItem;
import net.createcontour.material.MaterialSafety;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Issue #36 texture gun: eyedropper loading (world block, painted
 * shape, unpainted shape, invalid block), RMB paint through the hand
 * paint path (billing + refund), strip with refund, creative strip,
 * empty-gun RMB strip, and per-occupant (byte) targeting.
 */
@net.minecraftforge.gametest.GameTestHolder("create_contour")
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public class ContourTextureGunGameTests {

	private static final BlockPos P = new BlockPos(2, 1, 2);

	private static ItemStack gun() {
		return new ItemStack(ContourRegistries.CONTOUR_TEXTURE_GUN.get());
	}

	private static Player holder(GameTestHelper h, ItemStack gun,
		GameType type) {
		Player p = GameTestCompat.mockPlayer(h, type);
		p.setPos(Vec3.atCenterOf(h.absolutePos(P.south(2))));
		p.getInventory().clearContent();
		p.setItemInHand(InteractionHand.MAIN_HAND, gun);
		return p;
	}

	private static BlockHitResult hitTop(GameTestHelper h, BlockPos rel) {
		BlockPos abs = h.absolutePos(rel);
		return new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.25, 0),
			Direction.UP, abs, false);
	}

	private static ContourBlockEntity slab(GameTestHelper h, BlockPos rel) {
		h.setBlock(rel, ContourRegistries.CONTOUR_SLAB.get().defaultBlockState());
		return (ContourBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(rel));
	}

	@GameTest(template = "test_empty")
	public void textureGunLoadsFromBlocks(GameTestHelper h) {
		ItemStack g = gun();
		Player p = holder(h, g, GameType.SURVIVAL);
		h.assertTrue(ContourTextureGunItem.loadedPaint(g) == null,
			"new gun not empty");
		// a plain world block loads itself
		h.setBlock(P, Blocks.OAK_PLANKS);
		var r = ContourTextureGunItem.sample(h.getLevel(), p, g, hitTop(h, P));
		h.assertTrue(r.consumesAction(), "sample planks failed: " + r);
		h.assertTrue(ContourTextureGunItem.loadedPaint(g) == Blocks.OAK_PLANKS,
			"planks not loaded");
		// a painted shape loads its material, not itself
		ContourBlockEntity be = slab(h, P.east(2));
		be.applyPayload(Blocks.STONE_BRICKS.defaultBlockState(), 0,
			Direction.NORTH, false);
		ContourTextureGunItem.sample(h.getLevel(), p, g, hitTop(h, P.east(2)));
		h.assertTrue(ContourTextureGunItem.loadedPaint(g) == Blocks.STONE_BRICKS,
			"shape material not loaded: " + ContourTextureGunItem.loadedPaint(g));
		// an invalid block (block entity) leaves the gun unchanged
		h.setBlock(P.west(2), Blocks.CHEST);
		r = ContourTextureGunItem.sample(h.getLevel(), p, g, hitTop(h, P.west(2)));
		h.assertTrue(r == InteractionResult.FAIL, "chest accepted: " + r);
		h.assertTrue(ContourTextureGunItem.loadedPaint(g) == Blocks.STONE_BRICKS,
			"invalid sample clobbered the paint");
		// an unpainted shape empties the gun
		slab(h, P.north(2));
		ContourTextureGunItem.sample(h.getLevel(), p, g, hitTop(h, P.north(2)));
		h.assertTrue(ContourTextureGunItem.loadedPaint(g) == null,
			"unpainted shape did not empty the gun");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void textureGunPaintsAndRefunds(GameTestHelper h) {
		boolean was = ContourConfig.consumeMaterial();
		try {
			ContourConfig.setConsumeMaterialForTests(true);
			ItemStack g = gun();
			Player p = holder(h, g, GameType.SURVIVAL);
			ContourBlockEntity be = slab(h, P);
			be.applyPayload(Blocks.STONE.defaultBlockState(), 1,
				Direction.NORTH, false);
			h.assertTrue(ContourTextureGunItem.setPaint(g,
				Blocks.OAK_PLANKS.defaultBlockState()), "setPaint planks");
			// no planks in the inventory: refused, nothing changes
			var r = ContourTextureGunItem.apply(h.getLevel(), p,
				InteractionHand.MAIN_HAND, hitTop(h, P));
			h.assertTrue(!r.consumesAction(), "painted without planks: " + r);
			h.assertTrue(be.getMaterial().is(Blocks.STONE), "material changed");
			// with planks: repaint, one plank billed, old stone refunded
			p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 3));
			r = ContourTextureGunItem.apply(h.getLevel(), p,
				InteractionHand.MAIN_HAND, hitTop(h, P));
			h.assertTrue(r.consumesAction(), "paint failed: " + r);
			h.assertTrue(be.getMaterial().is(Blocks.OAK_PLANKS), "not repainted");
			h.assertTrue(be.getPaidUnits() == 1, "paid != 1: " + be.getPaidUnits());
			h.assertTrue(p.getInventory().countItem(Items.OAK_PLANKS) == 2,
				"plank not billed once");
			h.assertTrue(p.getInventory().countItem(Items.STONE) == 1,
				"old stone not refunded");
			h.assertTrue(p.getMainHandItem().getItem()
				instanceof ContourTextureGunItem, "gun left the hand");
		} finally {
			ContourConfig.setConsumeMaterialForTests(was);
		}
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void textureGunStripsAndRefunds(GameTestHelper h) {
		ItemStack g = gun();
		Player p = holder(h, g, GameType.SURVIVAL);
		ContourBlockEntity be = slab(h, P);
		be.applyPayload(Blocks.STONE.defaultBlockState(), 1,
			Direction.NORTH, false);
		var r = ContourTextureGunItem.strip(h.getLevel(), p, hitTop(h, P));
		h.assertTrue(r.consumesAction(), "strip failed: " + r);
		h.assertTrue(MaterialSafety.isNeutral(be.getMaterial()), "not neutral");
		h.assertTrue(be.getPaidUnits() == 0, "paid not cleared");
		h.assertTrue(p.getInventory().countItem(Items.STONE) == 1,
			"stone not refunded");
		h.assertTrue(h.getBlockState(P).is(ContourRegistries.CONTOUR_SLAB.get()),
			"strip broke the shape");
		// stripping an unpainted shape is a no-op
		r = ContourTextureGunItem.strip(h.getLevel(), p, hitTop(h, P));
		h.assertTrue(r == InteractionResult.FAIL, "stripped nothing: " + r);
		h.assertTrue(p.getInventory().countItem(Items.STONE) == 1,
			"second strip minted stone");
		// non-shapes are ignored
		h.setBlock(P.east(2), Blocks.STONE);
		r = ContourTextureGunItem.strip(h.getLevel(), p, hitTop(h, P.east(2)));
		h.assertTrue(r == InteractionResult.PASS, "stripped a non-shape: " + r);
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void textureGunEmptyRmbStripsCreativeNoRefund(GameTestHelper h) {
		ItemStack g = gun();
		Player p = holder(h, g, GameType.CREATIVE);
		p.getAbilities().instabuild = true;
		ContourBlockEntity be = slab(h, P);
		be.applyPayload(Blocks.STONE.defaultBlockState(), 1,
			Direction.NORTH, false);
		var r = ContourTextureGunItem.apply(h.getLevel(), p,
			InteractionHand.MAIN_HAND, hitTop(h, P));
		h.assertTrue(r.consumesAction(), "empty-gun RMB did not strip: " + r);
		h.assertTrue(MaterialSafety.isNeutral(be.getMaterial()), "not neutral");
		h.assertTrue(p.getInventory().countItem(Items.STONE) == 0,
			"creative strip refunded material");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void textureGunTargetsByteOccupant(GameTestHelper h) {
		ItemStack g = gun();
		Player p = holder(h, g, GameType.SURVIVAL);
		h.setBlock(P, ContourRegistries.CONTOUR_BYTE.get().defaultBlockState());
		ContourBlockEntity be = (ContourBlockEntity) h.getLevel()
			.getBlockEntity(h.absolutePos(P));
		be.applyPayload(Blocks.STONE.defaultBlockState(), 1,
			Direction.NORTH, false);
		h.assertTrue(be.addByteOccupant(7, Blocks.GOLD_BLOCK.defaultBlockState(), 1),
			"byte occupant not added");
		BlockPos abs = h.absolutePos(P);
		// hit inside octant 7 (x1y1z1): the occupant, not the host
		BlockHitResult hit = new BlockHitResult(
			Vec3.atLowerCornerOf(abs).add(0.75, 0.99, 0.75), Direction.UP,
			abs, false);
		ContourTextureGunItem.sample(h.getLevel(), p, g, hit);
		h.assertTrue(ContourTextureGunItem.loadedPaint(g) == Blocks.GOLD_BLOCK,
			"sample did not target the occupant");
		var r = ContourTextureGunItem.strip(h.getLevel(), p, hit);
		h.assertTrue(r.consumesAction(), "occupant strip failed: " + r);
		h.assertTrue(MaterialSafety.isNeutral(be.getOccupants().get(0).material()),
			"occupant not stripped");
		h.assertTrue(be.getMaterial().is(Blocks.STONE), "host paint touched");
		h.assertTrue(p.getInventory().countItem(Items.GOLD_BLOCK) == 1,
			"occupant paint not refunded");
		h.succeed();
	}
}
