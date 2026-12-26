package net.createcontour.item;

import java.util.List;
import net.createcontour.block.ContourBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.blockentity.ContourPaintable;
import net.createcontour.config.ContourConfig;
import net.createcontour.config.ContourRules;
import net.createcontour.material.MaterialPolicy;
import net.createcontour.material.MaterialPolicy.Reservation;
import net.createcontour.material.MaterialSafety;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Contour shape item. Items are always BLANK - paint lives on the world
 * block only, and breaking refunds the shape + the material item. The
 * `contour_*` payload keys remain parseable solely for legacy stacks
 * from before the drop rule changed; nothing mints them anymore.
 * `contour_material` = full BlockState compound, `contour_material_id` =
 * legacy string fallback, `contour_paid` (0..1), `contour_facing`,
 * `contour_top`.
 */
public class ContourBlockItem extends BlockItem {

	public ContourBlockItem(Block block) {
		super(block, new Properties());
	}

	// --- payload access ---

	@Nullable
	public static BlockState storedMaterial(HolderLookup.Provider provider, ItemStack stack) {
		CompoundTag tag = payloadTag(stack);
		try {
			BlockState s = null;
			if (tag.contains("contour_material"))
				s = MaterialSafety.normalize(NbtUtils.readBlockState(
					provider.lookupOrThrow(Registries.BLOCK), tag.getCompound("contour_material")));
			else if (tag.contains("contour_material_id")) {
				ResourceLocation id = ResourceLocation.parse(tag.getString("contour_material_id"));
				if (BuiltInRegistries.BLOCK.containsKey(id))
					s = MaterialSafety.normalize(BuiltInRegistries.BLOCK.get(id).defaultBlockState());
			}
			// validated payload only: invalid/air/removed/unsupported/neutral
			// stored states carry no material authority.
			return s != null && MaterialSafety.isAccepted(s) && !MaterialSafety.isNeutral(s)
				? s : null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** True when the frame carries an EXPLICIT stored material key (even
	 *  an invalid one) vs a blank item with no stored payload. */
	private static boolean hasExplicitStored(ItemStack stack) {
		CompoundTag tag = payloadTag(stack);
		return tag.contains("contour_material") || tag.contains("contour_material_id");
	}

	public static int storedPaid(ItemStack stack) {
		return Math.max(0, Math.min(1, payloadTag(stack).getInt("contour_paid")));
	}

	private static CompoundTag payloadTag(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? new CompoundTag() : data.copyTag();
	}

	public static void writePayload(ItemStack stack, BlockState material,
		int paidUnits, Direction facing, boolean top) {
		CompoundTag tag = new CompoundTag();
		tag.put("contour_material", NbtUtils.writeBlockState(material));
		tag.putInt("contour_paid", Math.max(0, Math.min(1, paidUnits)));
		tag.putString("contour_facing", facing.name());
		tag.putBoolean("contour_top", top);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.merge(tag));
	}

	public static void writePaid(ItemStack stack, int paid) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack,
			t -> t.putInt("contour_paid", Math.max(0, Math.min(1, paid))));
	}

	/** Removes ONLY our keys - never other mods' CUSTOM_DATA content. */
	public static void clearPayload(ItemStack stack) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
			t.remove("contour_material");
			t.remove("contour_material_id");
			t.remove("contour_paid");
			t.remove("contour_facing");
			t.remove("contour_top");
		});
	}

	// --- gestures ---

	/**
	 * A BlockPlaceContext carrying the material of the ORIGINAL clicked
	 * block, captured before any world mutation. Ordinary
	 * BlockPlaceContext callers fall back to sampling the clicked block.
	 */
	public static class ContourPlaceContext extends BlockPlaceContext {
		@Nullable
		public final BlockState lookMaterial;

		public ContourPlaceContext(UseOnContext context) {
			super(context);
			this.lookMaterial = lookMaterialAt(context);
		}

		/**
		 * Clicked-block look for paint-at-placement: a Contour target
		 * contributes its BE paint (appearance), never its own recursive
		 * host block; boards sample the sheet under the click instead
		 * (issue #24 - their host material is unused).
		 */
		@Nullable
		private static BlockState lookMaterialAt(UseOnContext context) {
			BlockState target = context.getLevel()
				.getBlockState(context.getClickedPos());
			// A Contour target contributes its BE paint (appearance), not its
			// own recursive host block - any ContourPaintable host counts
			// (copycat shapes AND kinetic hosts like the cogwheel).
			if (context.getLevel().getBlockEntity(context.getClickedPos())
					instanceof ContourPaintable be
				&& !MaterialSafety.isNeutral(be.getMaterial()))
				return be.getMaterial();
			// Issue #24: boards keep paint per face - the look samples
			// the sheet under the click (the clicked face when
			// occupied, else the sheet behind it).
			if (target.getBlock()
					instanceof net.createcontour.block.ContourBoardBlock
				&& context.getLevel().getBlockEntity(context.getClickedPos())
					instanceof ContourBlockEntity cbe) {
				BlockState look = cbe.boardLook(
					context.getClickedFace());
				if (look != null)
					return look;
			}
			BlockState norm = MaterialSafety.normalize(target);
			return MaterialSafety.isPaintable(norm) ? norm : null;
		}
	}

	/**
	 * Shape items never carry paint: sneak or not, every useOn is a
	 * plain placement. ContourPlaceContext still captures the clicked
	 * block's look for paint-at-placement QoL.
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		return place(new ContourPlaceContext(context));
	}

	private static BlockState offhandMaterial(BlockPlaceContext context, Player player) {
		if (player == null)
			return null;
		ItemStack off = player.getOffhandItem();
		if (off.getItem() instanceof ContourTextureGunItem) {
			if (!ContourRules.mayUseTool(player, off.getItem()))
				return null;
			Block loaded = ContourTextureGunItem.loadedPaint(off);
			return loaded == null ? null
				: MaterialSafety.sanitize(loaded.defaultBlockState());
		}
		if (off.getItem() instanceof BlockItem bi) {
			BlockState s = MaterialSafety.sanitize(bi.getBlock().defaultBlockState());
			return MaterialSafety.isNeutral(s) || !ContourRules.isPaintAllowed(s)
				? null : s;
		}
		return null;
	}

	private static Direction parseFacing(CompoundTag tag) {
		try {
			Direction d = Direction.valueOf(tag.getString("contour_facing"));
			return d.getAxis().isHorizontal() ? d : Direction.NORTH;
		} catch (IllegalArgumentException e) {
			return Direction.NORTH;
		}
	}

	/**
	 * Incoming paint resolution BEFORE any world/stack mutation:
	 * stored > offhand (a block, or a loaded texture gun) > clicked-block
	 * look (when the config allows it) > neutral.
	 */
	public static BlockState resolveIncoming(BlockPlaceContext context,
		ItemStack held, Player player) {
		// An explicit stored payload is authoritative - even when invalid:
		// it never retargets to offhand/look (conservation). Blank items
		// keep the offhand > look QoL precedence.
		if (hasExplicitStored(held))
			return storedMaterial(context.getLevel().registryAccess(), held);
		BlockState off = offhandMaterial(context, player);
		if (off != null)
			return off;
		if (!ContourConfig.copyClickedBlock()
			&& !(context.getLevel().getBlockEntity(context.getClickedPos())
				instanceof ContourPaintable))
			return null;
		if (context instanceof ContourPlaceContext cpc && cpc.lookMaterial != null)
			return cpc.lookMaterial;
		// Fallback (also hit by canBeReplaced inside the ctor, before
		// lookMaterial is assigned): sample the clicked block, and read a
		// Contour target's BE paint rather than its recursive host block.
		BlockPos pos = context.getClickedPos();
		BlockState clicked = context.getLevel().getBlockState(pos);
		if (context.getLevel().getBlockEntity(pos) instanceof ContourPaintable be
			&& !MaterialSafety.isNeutral(be.getMaterial()))
			return be.getMaterial();
		if (clicked.getBlock()
				instanceof net.createcontour.block.ContourBoardBlock
			&& context.getLevel().getBlockEntity(pos) instanceof ContourBlockEntity cbe) {
			BlockState look = cbe.boardLook(context.getClickedFace());
			if (look != null)
				return look;
		}
		BlockState norm = MaterialSafety.normalize(clicked);
		return MaterialSafety.isPaintable(norm) ? norm : null;
	}

	/**
	 * Escrowed placement: all billing decisions and inventory mutations
	 * happen BEFORE super.place; failure refunds the exact fragments.
	 */
	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		ItemStack held = context.getItemInHand();
		Player player = context.getPlayer();
		if (!ContourRules.isShapeAllowed(getBlock())) {
			ContourRules.tellShapeOff(player, getBlock());
			return InteractionResult.FAIL;
		}
		// BlockPlaceContext already resolves the placement cell
		// (clicked pos if replaceable, else adjacent) - do NOT re-offset.
		BlockPos placePos = context.getClickedPos();

		// --- pre-mutation snapshot ---
		ItemStack frameSnapshot = held.copy();
		BlockState preMaterial = storedMaterial(level.registryAccess(), held);
		int prePaid = storedPaid(held);
		BlockState beforeState = level.getBlockState(placePos);
		BlockEntity beforeBe = level.getBlockEntity(placePos);
		CompoundTag beforeBeTag = beforeBe == null ? null
			: beforeBe.saveWithFullMetadata(level.registryAccess());
		BlockState mergeMaterial = null;
		Direction mergeFacing = null;
		boolean mergeTop = false;
		boolean mergeFrozen = false;
		if ((beforeState.getBlock() instanceof net.createcontour.block.ContourSlabBlock
			|| beforeState.getBlock() instanceof net.createcontour.block.ContourStackBlock)
			&& beforeBe instanceof ContourBlockEntity mbe) {
			mergeMaterial = mbe.getMaterial();
			mergeFacing = mbe.getFacing();
			mergeTop = mbe.isTop();
			mergeFrozen = mbe.isFrozen();
		}
		boolean merge = mergeMaterial != null;
		if (mergeFrozen)
			return InteractionResult.FAIL; // frozen future payloads: no merge
		int mergePaid = merge && beforeBe instanceof ContourBlockEntity mbe2
			? mbe2.getPaidUnits() : 0;

		// --- resolve incoming paint + billing ---
		// Invalid/unregistered stored payloads resolve to a free neutral
		// placement (paid 0) - they never mint credit or charge.
		BlockState incoming = level.isClientSide ? null
			: resolveIncoming(context, held, player);
		boolean creative = player != null && player.getAbilities().instabuild;
		// PREPAID transfer requires real validated material + credit AND a
		// non-creative placement - creative never seeds free credit.
		boolean paidTransfer = !creative && preMaterial != null
			&& !MaterialSafety.isNeutral(preMaterial) && prePaid > 0;
		// A template (unpaid, non-neutral incoming material) with consume ON
		// + survival reserves the billed units up front - for fresh paint
		// AND merge. Stacks bill per whole eighth (ContourStackBlock): the
		// charge is the grown state's materialUnits minus what the clicked
		// cell already BILLED OR PAID, so only the layer that completes an
		// unpaid 8-stack is charged.
		int cost = 0;
		if (!level.isClientSide && !creative && !paidTransfer
			&& ContourConfig.consumeMaterial() && incoming != null
			&& !MaterialSafety.isNeutral(incoming)) {
			if (getBlock() instanceof net.createcontour.block.ContourStackBlock stack) {
				BlockState proposed = stack.getStateForPlacement(context);
				int newUnits = proposed != null && proposed.is(stack)
					? stack.materialUnits(proposed) : 0;
				int already = beforeState.is(stack)
					? Math.max(stack.materialUnits(beforeState), mergePaid)
					: 0;
				cost = Math.max(0, newUnits - already);
			} else {
				cost = 1;
			}
		}
		Reservation res = null;
		if (cost > 0) {
			if (player != null)
				res = MaterialPolicy.reserve(player,
					incoming.getBlock().asItem(), cost);
			if (res == null) {
				// Nothing was changed yet. A merge must match the stack's
				// paint and a stored payload never retargets, so those
				// refuse and say why. A fresh shape only borrowed the look
				// of its surroundings: place it unpainted instead, so
				// building never needs the block it happens to stand on.
				if (merge || hasExplicitStored(held)) {
					MaterialPolicy.tellMissing(player, incoming, cost);
					return InteractionResult.FAIL;
				}
				incoming = MaterialSafety.neutral();
				cost = 0;
			}
		}

		// --- issue #22: UNIVERSAL occupant merge - any Contour shape item
		// clicked into a multipart host cell resolves an occupant spec
		// (kind+slot); the cell accepts it when the intra-kind lattice
		// claim is free AND the candidate boxes are geometrically
		// disjoint from every different-kind occupant and a
		// different-kind host's own footprint. Same-block setBlock only
		// happens for a board-face claim on a board host (its flag IS
		// the channel's claim surface); every other merge is a pure
		// occupant add with no blockstate write. The cell may also be
		// reached through the floor or wall behind its free part; the
		// claim is then the piece lying on that surface. ---
		if (beforeBe instanceof ContourBlockEntity tbe
			&& ContourBlockEntity.hostKind(beforeState) != null) {
			ContourBlockEntity.OccupantSpec spec = ContourBlockEntity
				.specFor(getBlock(), context);
			if (spec != null) {
				// Same refusals as a first piece: no room, or someone
				// is standing there.
				if (tbe.isFrozen()
					|| !tbe.canMergeOccupant(spec.kind(), spec.slot())
					|| !level.isUnobstructed(null, ContourBlockEntity
						.claimShape(spec, placePos))) {
					MaterialPolicy.refund(res);
					return InteractionResult.FAIL;
				}
				if (level.isClientSide) {
					playMergeSound(level, player, placePos, beforeState);
					return InteractionResult.sidedSuccess(true);
				}
				boolean sheetOnBoard = spec.kind()
						== ContourBlockEntity.OccupantKind.BOARD
					&& beforeState.getBlock()
						instanceof net.createcontour.block.ContourBoardBlock;
				// A shared cell changes no blockstate, so claim mods
				// would never hear of it: ask them here. Sheets joining
				// a board do change it and are reported by the loader.
				if (!sheetOnBoard && EventHooks.onBlockPlace(player,
						BlockSnapshot.create(level.dimension(), level,
							placePos), context.getClickedFace())) {
					MaterialPolicy.refund(res);
					return InteractionResult.FAIL;
				}
				if (sheetOnBoard) {
					// The board channel's claim surface is blockstate:
					// join the face flag first so the record lands
					// against a present face.
					Direction face = Direction.values()[spec.slot()];
					if (!level.setBlock(placePos, beforeState.setValue(
						net.createcontour.block.ContourBoardBlock
							.faceProperty(face), true),
						Block.UPDATE_ALL)) {
						MaterialPolicy.refund(res);
						return InteractionResult.FAIL;
					}
				}
				if (tbe.addOccupant(spec.kind(), spec.slot(),
					incoming != null ? incoming
						: MaterialSafety.neutral(),
					paidTransfer ? Math.min(prePaid, 1)
						: (creative ? 0 : cost))) {
					held.shrink(1);
					playMergeSound(level, player, placePos, beforeState);
					return InteractionResult.sidedSuccess(false);
				}
				MaterialPolicy.refund(res);
				return InteractionResult.FAIL;
			}
		}

		InteractionResult result = super.place(context);
		if (!result.consumesAction()) {
			MaterialPolicy.refund(res);
			return result;
		}
		if (level.isClientSide)
			return result;

		BlockEntity be = level.getBlockEntity(placePos);
		if (!(be instanceof ContourPaintable cbe)) {
			// Placement succeeded but our BE is missing: roll back world,
			// frame (full components) and reservation exactly.
			level.setBlock(placePos, beforeState, Block.UPDATE_ALL);
			if (beforeBeTag != null && level.getBlockEntity(placePos) != null)
				level.getBlockEntity(placePos).loadWithComponents(beforeBeTag,
					level.registryAccess());
			MaterialPolicy.refund(res);
			held.setCount(frameSnapshot.getCount());
			return InteractionResult.FAIL;
		}

		boolean top = payloadTag(frameSnapshot).contains("contour_top")
			? payloadTag(frameSnapshot).getBoolean("contour_top") : cbe.isTop();
		Direction facing = payloadTag(frameSnapshot).contains("contour_facing")
			? parseFacing(payloadTag(frameSnapshot)) : cbe.getFacing();
		BlockState placed = level.getBlockState(placePos);

		if (merge && placed.getBlock() == beforeState.getBlock()) {
			// Same-block merge (slab->double, layers/slice +1): rebuild
			// owned state from the PRE-MUTATION snapshot (never the
			// post-super imported BE data) + incoming paid.
			int incomingPaid = paidTransfer ? 1 : res != null ? res.totalCount() : 0;
			cbe.applyPayload(mergeMaterial, mergePaid + incomingPaid,
				mergeFacing, mergeTop);
			return result;
		}
		if (placed.getBlock()
				instanceof net.createcontour.block.ContourBoardBlock
			&& cbe instanceof ContourBlockEntity cbe2) {
			// Boards paint per face, never per host: seed one occupant
			// record per present face flag (placement sets exactly one,
			// or joins an existing cell via the merge branch above),
			// then scrub the host ledger to neutral so imported vanilla
			// BE data cannot leave operational credit behind.
			BlockState mat;
			int paid;
			if (paidTransfer) {
				mat = preMaterial;
				paid = Math.min(prePaid, 1);
			} else if (incoming != null
				&& !MaterialSafety.isNeutral(incoming)) {
				mat = incoming;
				paid = res != null ? 1 : 0;
			} else {
				mat = MaterialSafety.neutral();
				paid = 0;
			}
			for (Direction d : Direction.values())
				if (net.createcontour.block.ContourBoardBlock
					.facePresent(placed, d)
					&& cbe2.boardOccupantIndex(d.ordinal()) < 0)
					cbe2.addBoardOccupant(d.ordinal(), mat, paid);
			cbe2.applyPayload(MaterialSafety.neutral(), 0, facing, top);
			return result;
		}
		if (paidTransfer) {
			// PREPAID transfer: ledger moves once, no charge.
			cbe.applyPayload(preMaterial, 1, facing, top);
		} else if (incoming != null && !MaterialSafety.isNeutral(incoming)) {
			cbe.applyPayload(incoming, res != null ? res.totalCount() : 0,
				facing, top);
		} else {
			// Neutral placement: imported vanilla BE data must not leave
			// operational credit behind.
			cbe.applyPayload(MaterialSafety.neutral(), 0, facing, top);
		}
		if (placed.getBlock() instanceof ContourBlock shape)
			shape.afterPaintToolChange(level, placePos); // doors: upper half
		return result;
	}

	/** The sound a first piece makes; the placing client plays its own. */
	private static void playMergeSound(Level level, @Nullable Player player,
		BlockPos pos, BlockState state) {
		SoundType snd = state.getSoundType(level, pos, player);
		level.playSound(player, pos, snd.getPlaceSound(), SoundSource.BLOCKS,
			(snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context,
		List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable(
			"item.create_contour.tooltip.gestures"));
	}
}
