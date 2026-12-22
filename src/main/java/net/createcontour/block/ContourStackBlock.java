package net.createcontour.block;

import net.createcontour.blockentity.ContourBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Shapes built up one item at a time, like snow layers: a fresh
 * placement is one layer, clicking the stack with the same item adds
 * one, up to eight.
 *
 * Economics (ADR-018), the same for every stack: each layer is one shape
 * item, given back on break. Paint is billed in whole items at
 * floor(size/8), so a full stack costs one material item like any other
 * shape and a partial stack paints free (fractions of an item cannot be
 * charged, so they round down and are never refunded either). The wrench
 * takes the top layer off and hands it back; what was already paid for
 * paint stays on the ledger, refunded on break.
 */
public abstract class ContourStackBlock extends ContourBlock {

	protected ContourStackBlock(Properties pProperties) {
		super(pProperties);
	}

	/** The 1..8 layer count. */
	public abstract IntegerProperty sizeProperty();

	public final int size(BlockState state) {
		return state.getValue(sizeProperty());
	}

	@Override
	public int hostUnits(BlockState state) {
		return size(state);
	}

	@Override
	public int materialUnits(BlockState state) {
		return size(state) / 8;
	}

	/**
	 * The stack already in the clicked cell with one more layer, or null
	 * when this placement starts a new stack.
	 */
	@org.jetbrains.annotations.Nullable
	protected BlockState grown(BlockPlaceContext ctx) {
		BlockState existing = ctx.getLevel().getBlockState(ctx.getClickedPos());
		return existing.is(this) ? withWater(existing.setValue(sizeProperty(),
			Math.min(8, size(existing) + 1)), ctx) : null;
	}

	/**
	 * Merge eligibility: same item + room to grow + same FULL paint.
	 * Paint mismatches fall through to the adjacent cell like the slab.
	 */
	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
		return size(state) < 8
			&& ctx.getItemInHand().is(asItem())
			&& sameMaterial(ctx, ctx.getClickedPos());
	}

	/**
	 * Wrench = take the TOP layer off through the shared atomic swap and
	 * hand its blank item back. The last layer stays: sneak-wrench is the
	 * pickup gesture.
	 */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (size(state) <= 1)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.sidedSuccess(true);
		if (!(level.getBlockEntity(pos) instanceof ContourBlockEntity be)
			|| be.isFrozen())
			return InteractionResult.PASS;
		BlockState newState = state.setValue(sizeProperty(), size(state) - 1);
		CompoundTag snap = be.saveWithFullMetadata(level.registryAccess());
		if (!level.setBlock(pos, newState, Block.UPDATE_ALL)) {
			level.setBlock(pos, state, Block.UPDATE_ALL);
			return InteractionResult.FAIL;
		}
		if (!(level.getBlockEntity(pos) instanceof ContourBlockEntity nbe)) {
			// Rollback: restore the original block AND serialized fields.
			level.setBlock(pos, state, Block.UPDATE_ALL);
			if (level.getBlockEntity(pos) instanceof ContourBlockEntity old) {
				old.loadWithComponents(snap, level.registryAccess());
				old.setMaterial(old.getMaterial());
			}
			return InteractionResult.FAIL;
		}
		nbe.loadWithComponents(snap, level.registryAccess());
		// Owned refresh seam: NBT load does not fire afterOwnedMutation.
		nbe.setMaterial(nbe.getMaterial());
		ItemStack layer = new ItemStack(asItem());
		if (player == null || !player.getInventory().add(layer))
			popResource(level, pos, layer);
		return InteractionResult.sidedSuccess(false);
	}

	@Override
	protected Block nextInFamily() {
		return null;
	}
}
