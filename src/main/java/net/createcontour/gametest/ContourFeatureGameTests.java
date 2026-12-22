package net.createcontour.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.blockentity.ContourSignBlockEntity;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.material.MaterialSafety;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Stonecutting, sign colours and build permission. */
@net.neoforged.neoforge.gametest.GameTestHolder("create_contour")
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public class ContourFeatureGameTests {

	private static final BlockPos P = new BlockPos(2, 3, 2);

	/** Clicks as the game does: the block first, then the held item. */
	private static ItemStack click(GameTestHelper h, Item held, boolean build) {
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.getAbilities().mayBuild = build;
		ItemStack stack = new ItemStack(held, 2);
		p.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos a = h.absolutePos(P);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(a),
			Direction.UP, a, false);
		if (!h.getBlockState(P).useItemOn(stack, h.getLevel(), p,
			InteractionHand.MAIN_HAND, hit).consumesAction())
			stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
		return stack;
	}

	private static ContourSignBlockEntity sign(GameTestHelper h) {
		return (ContourSignBlockEntity) h.getLevel()
			.getBlockEntity(h.absolutePos(P));
	}

	@GameTest(template = "test_empty")
	public void signTakesDyeAndGlowAndKeepsThem(GameTestHelper h) {
		h.setBlock(P, ContourRegistries.CONTOUR_SIGN.get()
			.defaultBlockState());
		h.assertTrue(click(h, Items.RED_DYE, true).getCount() == 1,
			"dyeing a sign must use one dye");
		h.assertTrue(click(h, Items.RED_DYE, true).getCount() == 2,
			"the same colour again must be free");
		h.assertTrue(click(h, Items.GLOW_INK_SAC, true).getCount() == 1,
			"glow ink must be used up");
		CompoundTag saved = sign(h).saveWithFullMetadata(
			h.getLevel().registryAccess());
		h.setBlock(P, Blocks.AIR);
		h.setBlock(P, ContourRegistries.CONTOUR_SIGN.get()
			.defaultBlockState());
		sign(h).loadWithComponents(saved, h.getLevel().registryAccess());
		h.assertTrue(sign(h).saveWithFullMetadata(
			h.getLevel().registryAccess()).equals(saved),
			"colour or glow lost on reload");
		h.assertFalse(sign(h).setColor(DyeColor.RED),
			"reloaded sign is not red");
		h.assertFalse(sign(h).setGlowing(true),
			"reloaded sign does not glow");
		click(h, Items.INK_SAC, true);
		h.assertTrue(sign(h).setGlowing(true), "ink did not stop the glow");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void adventurePlayersCannotRepaint(GameTestHelper h) {
		h.setBlock(P, ContourRegistries.CONTOUR_STAIRS.get()
			.defaultBlockState());
		click(h, Items.OAK_PLANKS, false);
		ContourBlockEntity be = (ContourBlockEntity) h.getLevel()
			.getBlockEntity(h.absolutePos(P));
		h.assertTrue(MaterialSafety.isNeutral(be.getMaterial()),
			"painted without build permission");
		click(h, Items.OAK_PLANKS, true);
		h.assertTrue(be.getMaterial().is(Blocks.OAK_PLANKS),
			"a normal player could not paint");
		h.setBlock(P, ContourRegistries.CONTOUR_COGWHEEL.get()
			.defaultBlockState());
		click(h, Items.OAK_PLANKS, false);
		h.assertTrue(MaterialSafety.isNeutral(((net.createcontour.blockentity
			.ContourPaintable) h.getLevel().getBlockEntity(h.absolutePos(P)))
				.getMaterial()), "cogwheel painted without build permission");
		h.setBlock(P, ContourRegistries.CONTOUR_SIGN.get()
			.defaultBlockState());
		h.assertTrue(click(h, Items.RED_DYE, false).getCount() == 2,
			"sign dyed without build permission");
		h.succeed();
	}

	@GameTest(template = "test_empty")
	public void stonecutterMakesEveryPieceFromEveryPiece(GameTestHelper h) {
		Set<Item> pieces = new HashSet<>();
		pieces.add(ContourRegistries.CONTOUR_BLANK_ITEM.get());
		for (Block b : BuiltInRegistries.BLOCK)
			if (b.asItem() instanceof ContourBlockItem)
				pieces.add(b.asItem());
		List<String> wrong = new ArrayList<>();
		for (Item from : pieces) {
			Set<Item> made = new HashSet<>();
			for (var r : h.getLevel().getRecipeManager().getRecipesFor(
				RecipeType.STONECUTTING,
				new SingleRecipeInput(new ItemStack(from)), h.getLevel())) {
				ItemStack out = r.value().getResultItem(
					h.getLevel().registryAccess());
				made.add(out.getItem());
				if (out.getCount() != 1)
					wrong.add(from + " gives " + out);
			}
			for (Item to : pieces)
				if (!made.contains(to))
					wrong.add(from + " cannot become " + to);
		}
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong, first "
			+ wrong.stream().limit(5).toList());
		h.succeed();
	}
}
