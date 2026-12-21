package net.createcontour.item;

import java.util.List;
import net.createcontour.block.ContourBlock;
import net.createcontour.blockentity.ContourPaintable;
import net.createcontour.config.ContourConfig;
import net.createcontour.material.MaterialPolicy;
import net.createcontour.material.MaterialSafety;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.createcontour.compat.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Contour Texture Gun (issue #36): takes paint off Contour shapes and
 * puts other paint on, without breaking them.
 *
 * - Sneak+RMB a block: load it as the paint (eyedropper). A painted
 *   Contour shape loads its material; an unpainted one empties the gun.
 * - Sneak+RMB the air: empty the gun.
 * - RMB a Contour shape: paint it with the loaded block through the
 *   block's own hand-paint path (same targeting, MaterialPolicy
 *   billing and refunds). An empty gun strips instead.
 * - LMB a Contour shape: strip its paint back to neutral and refund
 *   the paid material items. The gun never breaks blocks.
 *
 * The loaded block id lives in `contour_paint` custom data. Gestures
 * are dispatched from {@link ContourPlacerEvents} so they run before
 * the target block's own interaction (doors, levers, buttons).
 */
public class ContourTextureGunItem extends Item {

	private static final String PAINT_KEY = "contour_paint";

	public ContourTextureGunItem(Properties properties) {
		super(properties);
	}

	/** 1.20.1: the animated tool BEWLR (main: RegisterClientExtensionsEvent). */
	@Override
	public void initializeClient(java.util.function.Consumer<
		net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
		consumer.accept(net.createcontour.client.ContourToolItemRenderer.EXTENSIONS);
	}

	// --- loaded paint (item-stack local, server authored) ---

	/**
	 * The block a candidate state loads as: its item form's block (wall
	 * torches load as torches, so the paint can be billed and applied),
	 * or null when it has no block item or is not valid paint.
	 */
	@Nullable
	public static Block paintBlockFor(@Nullable BlockState state) {
		if (state == null)
			return null;
		if (!(state.getBlock().asItem() instanceof BlockItem bi))
			return null;
		Block b = bi.getBlock();
		return MaterialSafety.isAccepted(
			MaterialSafety.normalize(b.defaultBlockState())) ? b : null;
	}

	/** The loaded paint block, or null for an empty (strip-mode) gun. */
	@Nullable
	public static Block loadedPaint(ItemStack stack) {
		CustomData data = CustomData.get(stack);
		if (data == null)
			return null;
		CompoundTag tag = data.copyTag();
		if (!tag.contains(PAINT_KEY))
			return null;
		ResourceLocation id = ResourceLocation.tryParse(tag.getString(PAINT_KEY));
		if (id == null || !BuiltInRegistries.BLOCK.containsKey(id))
			return null;
		return paintBlockFor(BuiltInRegistries.BLOCK.get(id).defaultBlockState());
	}

	/** Loads `state` as the paint; false (gun unchanged) when invalid. */
	public static boolean setPaint(ItemStack stack, @Nullable BlockState state) {
		Block b = paintBlockFor(state);
		if (b == null)
			return false;
		ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
		CustomData.update(stack,
			t -> t.putString(PAINT_KEY, id.toString()));
		return true;
	}

	public static void clearPaint(ItemStack stack) {
		CustomData data = CustomData.get(stack);
		if (data == null || !data.copyTag().contains(PAINT_KEY))
			return;
		CustomData.update(stack,
			t -> t.remove(PAINT_KEY));
		CustomData after = CustomData.get(stack);
		if (after != null && after.isEmpty())
			CustomData.remove(stack);
	}

	/** True for any block whose paint this gun can read or change. */
	public static boolean isPaintTarget(Level level, BlockPos pos) {
		return level.getBlockState(pos).getBlock() instanceof ContourBlock
			|| level.getBlockEntity(pos) instanceof ContourPaintable;
	}

	// --- gestures (server authoritative) ---

	/**
	 * Eyedropper: load the material under the click. Contour shapes give
	 * their (targeted occupant's) material, any other block itself.
	 */
	public static InteractionResult sample(Level level, Player player,
		ItemStack gun, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		BlockState source;
		if (state.getBlock() instanceof ContourBlock cb)
			source = cb.materialAt(level, pos, state, hit);
		else if (level.getBlockEntity(pos) instanceof ContourPaintable be)
			source = be.getMaterial();
		else
			source = state;
		boolean contour = isPaintTarget(level, pos);
		if (contour && (source == null || MaterialSafety.isNeutral(source))) {
			clearPaint(gun);
			feedback(level, player, pos, SoundEvents.BOTTLE_EMPTY,
				Component.translatable("create_contour.texture_gun.emptied"));
			return InteractionResult.SUCCESS;
		}
		if (!setPaint(gun, source)) {
			feedback(level, player, pos, null, Component.translatable(
				"create_contour.texture_gun.invalid",
				state.getBlock().getName()).withStyle(ChatFormatting.RED));
			return InteractionResult.FAIL;
		}
		Block loaded = loadedPaint(gun);
		feedback(level, player, pos, SoundEvents.BOTTLE_FILL,
			Component.translatable("create_contour.texture_gun.loaded",
				loaded == null ? state.getBlock().getName() : loaded.getName()));
		return InteractionResult.SUCCESS;
	}

	/**
	 * RMB on a Contour shape: paint with the loaded block, or strip when
	 * the gun is empty. Painting runs the block's own hand-paint path
	 * with a one-item key stack of the loaded block, so targeting,
	 * billing (taken from the inventory, never from the key) and refunds
	 * are exactly those of painting by hand.
	 */
	public static InteractionResult apply(Level level, Player player,
		InteractionHand hand, BlockHitResult hit) {
		ItemStack gun = player.getItemInHand(hand);
		Block paint = loadedPaint(gun);
		BlockPos pos = hit.getBlockPos();
		if (!isPaintTarget(level, pos))
			return InteractionResult.PASS;
		if (paint == null)
			return strip(level, player, hit);
		BlockState state = level.getBlockState(pos);
		BlockState before = currentMaterial(level, pos, state, hit);
		ItemStack key = new ItemStack(paint.asItem());
		var r = net.createcontour.compat.ItemUseTarget.useItemOn(state, key, level, player, hand, hit);
		if (r.consumesAction()) {
			BlockState after = currentMaterial(level, pos, state, hit);
			if (before == null || after == null
				|| before.getBlock() != after.getBlock())
				feedback(level, player, pos, SoundEvents.DYE_USE, null);
			return InteractionResult.SUCCESS;
		}
		if (r == net.createcontour.compat.ItemInteractionResult.FAIL
			&& ContourConfig.consumeMaterial()
			&& !player.getAbilities().instabuild)
			feedback(level, player, pos, null, Component.translatable(
				"create_contour.texture_gun.missing", paint.getName())
				.withStyle(ChatFormatting.RED));
		return InteractionResult.FAIL;
	}

	/** LMB (or RMB with an empty gun): strip paint and refund it. */
	public static InteractionResult strip(Level level, Player player,
		BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		boolean changed;
		if (state.getBlock() instanceof ContourBlock cb)
			changed = cb.stripPaintAt(level, pos, state, player, hit);
		else if (level.getBlockEntity(pos) instanceof ContourPaintable be)
			changed = MaterialPolicy.strip(level, be, player);
		else
			return InteractionResult.PASS;
		if (!changed)
			return InteractionResult.FAIL;
		feedback(level, player, pos, SoundEvents.AXE_SCRAPE, null);
		return InteractionResult.SUCCESS;
	}

	@Nullable
	private static BlockState currentMaterial(Level level, BlockPos pos,
		BlockState state, BlockHitResult hit) {
		if (state.getBlock() instanceof ContourBlock cb)
			return cb.materialAt(level, pos, state, hit);
		if (level.getBlockEntity(pos) instanceof ContourPaintable be)
			return be.getMaterial();
		return null;
	}

	private static void feedback(Level level, Player player, BlockPos pos,
		@Nullable SoundEvent sound, @Nullable Component message) {
		if (level.isClientSide)
			return;
		if (sound != null)
			level.playSound(null, pos, sound, SoundSource.PLAYERS, 0.8f, 1.1f);
		if (message != null)
			player.displayClientMessage(message, true);
	}

	// --- vanilla item hooks (air clicks; block clicks go via events) ---

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player,
		InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown() && loadedPaint(stack) != null) {
			if (!level.isClientSide) {
				clearPaint(stack);
				feedback(level, player, player.blockPosition(),
					SoundEvents.BOTTLE_EMPTY, Component.translatable(
						"create_contour.texture_gun.emptied"));
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		return InteractionResultHolder.pass(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level context,
		List<Component> tooltip, TooltipFlag flag) {
		Block paint = loadedPaint(stack);
		tooltip.add(paint == null
			? Component.translatable("create_contour.texture_gun.paint_none")
				.withStyle(ChatFormatting.GRAY)
			: Component.translatable("create_contour.texture_gun.paint",
				paint.getName()).withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable(
			"item.create_contour.contour_texture_gun.tooltip")
			.withStyle(ChatFormatting.DARK_GRAY));
	}
}
