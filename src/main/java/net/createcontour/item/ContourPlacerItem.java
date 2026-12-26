package net.createcontour.item;

import java.util.List;
import net.createcontour.block.ContourBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.client.ContourPlacerClient;
import net.createcontour.config.ContourConfig;
import net.createcontour.config.ContourRules;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.createcontour.compat.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Contour Placer: the shape "place gun". Consumes contour_blank
 * feedstock - left-click on a face places the configured shape,
 * right-click on a Contour shape swoops it back into one blank,
 * sneak+right-click opens the shape selector. The
 * configured shape id lives in `contour_shape` custom data.
 */
public class ContourPlacerItem extends Item {

	private static final String SHAPE_KEY = "contour_shape";

	public ContourPlacerItem(Properties properties) {
		super(properties);
	}

	/** 1.20.1: the animated tool BEWLR (main: RegisterClientExtensionsEvent). */
	@Override
	public void initializeClient(java.util.function.Consumer<
		net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
		consumer.accept(net.createcontour.client.ContourToolItemRenderer.EXTENSIONS);
	}

	// --- selection state (item-stack local, server authored) ---

	@Nullable
	public static ResourceLocation selectedShapeId(ItemStack stack) {
		CustomData data = CustomData.get(stack);
		if (data == null)
			return null;
		CompoundTag tag = data.copyTag();
		if (!tag.contains(SHAPE_KEY))
			return null;
		ResourceLocation id = ResourceLocation.tryParse(tag.getString(SHAPE_KEY));
		return id != null && BuiltInRegistries.ITEM
			.get(id) instanceof ContourBlockItem ? id : null;
	}

	/**
	 * The block the gun would place: stored selection when valid,
	 * otherwise the default contour slab. Always a ContourBlock.
	 */
	public static Block selectedBlock(ItemStack stack) {
		ResourceLocation id = selectedShapeId(stack);
		if (id != null && BuiltInRegistries.ITEM.get(id)
			instanceof ContourBlockItem cbi)
			return cbi.getBlock();
		return ContourRegistries.CONTOUR_SLAB.get();
	}

	/** Writes the selection onto the gun stack; rejects ids that are no
	 *  shape or one the server turned off. */
	public static boolean setShape(ItemStack stack, ResourceLocation shapeId) {
		if (!(BuiltInRegistries.ITEM.get(shapeId) instanceof ContourBlockItem shape)
			|| !ContourRules.isShapeAllowed(shape.getBlock()))
			return false;
		CustomData.update(stack,
			t -> t.putString(SHAPE_KEY, shapeId.toString()));
		return true;
	}

	// --- gestures ---

	/** Total contour_blank feedstock across the main inventory. */
	private static int blankCount(Player player) {
		int n = 0;
		for (ItemStack s : player.getInventory().items)
			if (s.is(ContourRegistries.CONTOUR_BLANK_ITEM.get()))
				n += s.getCount();
		return n;
	}

	/** Shrinks `count` blanks across inventory stacks (call AFTER the
	 *  blankCount check so the full count is always available). */
	private static void consumeBlanks(Player player, int count) {
		var items = player.getInventory().items;
		for (int i = 0; i < items.size() && count > 0; i++) {
			ItemStack s = items.get(i);
			if (s.is(ContourRegistries.CONTOUR_BLANK_ITEM.get())) {
				int take = Math.min(count, s.getCount());
				s.shrink(take);
				count -= take;
			}
		}
	}

	/**
	 * Left-click placement: exactly what placing the shape item by hand on
	 * that face does (stacking, sharing a cell, painting from the offhand,
	 * placement events for claim mods), paid with contour_blanks in
	 * survival (one unless the server says otherwise).
	 */
	public static InteractionResult tryPlace(Level level, Player player,
		InteractionHand hand, BlockPos pos, @Nullable Direction face) {
		return tryPlace(level, player, hand, face == null ? null
			: new BlockHitResult(Vec3.atCenterOf(pos).add(
				face.getStepX() * 0.5, face.getStepY() * 0.5,
				face.getStepZ() * 0.5), face, pos, false));
	}

	/** As above with the exact point under the crosshair. */
	public static InteractionResult tryPlace(Level level, Player player,
		InteractionHand hand, @Nullable BlockHitResult hit) {
		ItemStack gun = player.getItemInHand(hand);
		if (!(gun.getItem() instanceof ContourPlacerItem) || hit == null)
			return InteractionResult.PASS;
		if (!ContourRules.mayUseTool(player, gun.getItem())) {
			ContourRules.tellToolOff(player, gun.getItem());
			return InteractionResult.FAIL;
		}
		Block block = selectedBlock(gun);
		boolean creative = player.getAbilities().instabuild;
		int price = creative ? 0 : ContourConfig.PLACER_BLANKS.get();
		if (blankCount(player) < price) {
			player.displayClientMessage((price == 1 ? Component.translatable(
				"create_contour.placer.no_blanks") : Component.translatable(
					"create_contour.placer.few_blanks", price)).withStyle(
					net.minecraft.ChatFormatting.RED), true);
			return InteractionResult.FAIL;
		}
		// Two, so the borrowed stack never empties: an emptied stack makes
		// hotbar-refill mods swap out whatever the hand holds - the placer.
		ItemStack shape = new ItemStack(block.asItem(), 2);
		InteractionResult placed = ForgeHooks.onPlaceItemIntoWorld(
			new UseOnContext(level, player, hand, shape, hit));
		if (!placed.consumesAction())
			return InteractionResult.FAIL;
		consumeBlanks(player, price);
		// Vanilla lets the placing client play its own sound, but only the
		// server knows about this placement.
		if (player instanceof ServerPlayer builder) {
			SoundType snd = block.defaultBlockState().getSoundType();
			builder.playNotifySound(snd.getPlaceSound(), SoundSource.BLOCKS,
				(snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Right-click reclaim: a Contour shape is lifted whole - no drops -
	 * and converted back into contour blanks, with its paint handed back.
	 * PASS on anything else.
	 */
	public static InteractionResult trySwoop(Level level, Player player,
		BlockPos clicked) {
		BlockState clickedState = level.getBlockState(clicked);
		if (!(clickedState.getBlock() instanceof ContourBlock contour))
			return InteractionResult.PASS;
		if (!ContourConfig.PLACER_RECLAIM.get())
			return InteractionResult.PASS;
		// Doors keep their items and paint on the lower half.
		BlockPos pos = contour.ledgerPos(clickedState, clicked);
		BlockState state = level.getBlockState(pos);
		if (!state.is(contour)
			|| !(level.getBlockEntity(pos) instanceof ContourBlockEntity be)
			|| be.isFrozen()
			|| !ToolAccess.mayBreak(level, player, pos, state))
			return InteractionResult.FAIL;
		boolean creative = player.getAbilities().instabuild;
		java.util.List<ItemStack> drops = new java.util.ArrayList<>();
		if (!creative)
			for (ItemStack d : contour.ledgerDrops(state, be))
				drops.add(d.getItem() instanceof ContourBlockItem
					? new ItemStack(ContourRegistries.CONTOUR_BLANK_ITEM.get(), d.getCount())
					: d);
		SoundType snd = state.getSoundType(level, pos, player);
		// The other half of a door goes first, or it would drop an item.
		if (!pos.equals(clicked))
			level.setBlock(clicked, clickedState.getFluidState().createLegacyBlock(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		else if (level.getBlockState(pos.above()).is(contour)
			&& pos.equals(contour.ledgerPos(level.getBlockState(pos.above()),
				pos.above())))
			level.setBlock(pos.above(), level.getFluidState(pos.above())
				.createLegacyBlock(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		if (!level.removeBlock(pos, false))
			return InteractionResult.FAIL;
		level.playSound(null, pos, snd.getBreakSound(), SoundSource.BLOCKS,
			(snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);
		for (ItemStack stack : drops)
			if (!player.getInventory().add(stack))
				player.drop(stack, false);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		Level level = context.getLevel();
		if (player == null)
			return InteractionResult.PASS;
		if (!ContourRules.mayUseTool(player, this)) {
			ContourRules.tellToolOff(player, this);
			return InteractionResult.FAIL;
		}
		if (player.isShiftKeyDown()) {
			if (level.isClientSide && FMLEnvironment.dist == Dist.CLIENT)
				ContourPlacerClient.openPlacerScreen();
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		InteractionResult r = level.isClientSide
			? trySwoopPreview(level, context.getClickedPos())
			: trySwoop(level, player, context.getClickedPos());
		if (level.isClientSide && r.consumesAction()
			&& FMLEnvironment.dist == Dist.CLIENT)
			net.createcontour.client.ContourToolAnimation.kick(context.getHand());
		return r;
	}

	private static InteractionResult trySwoopPreview(Level level, BlockPos pos) {
		return ContourConfig.PLACER_RECLAIM.get()
			&& level.getBlockState(pos).getBlock() instanceof ContourBlock
			? InteractionResult.sidedSuccess(true) : InteractionResult.PASS;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player,
		InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) {
			if (!ContourRules.mayUseTool(player, this)) {
				ContourRules.tellToolOff(player, this);
				return InteractionResultHolder.fail(stack);
			}
			if (level.isClientSide && FMLEnvironment.dist == Dist.CLIENT)
				ContourPlacerClient.openPlacerScreen();
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		return InteractionResultHolder.pass(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level context,
		List<Component> tooltip, TooltipFlag flag) {
		ResourceLocation id = selectedShapeId(stack);
		tooltip.add(Component.translatable("item.create_contour.contour_placer.shape",
			id == null ? Component.translatable("block.create_contour.contour_slab")
				: Component.translatable(
					"block." + id.getNamespace() + "." + id.getPath())));
		tooltip.add(Component.translatable(
			"item.create_contour.contour_placer.tooltip"));
	}
}
