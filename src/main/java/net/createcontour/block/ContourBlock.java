package net.createcontour.block;

import java.util.List;
import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.WaterloggedCopycatBlock;
import com.simibubi.create.foundation.block.IBE;
import net.createcontour.blockentity.ContourBlockEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.createcontour.config.ContourRules;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.material.MaterialPolicy;
import net.createcontour.material.MaterialSafety;
import net.createcontour.item.ToolAccess;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.createcontour.compat.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared base for Create: Contour shapes. Extends Create's
 * WaterloggedCopycatBlock; material acceptance is narrowed by
 * MaterialSafety; economics/gestures are owned here (the base defaults -
 * wrench strips material, onRemove pops loose material - would violate
 * the paid-ledger design, so the accounting surface is fully owned).
 */
public abstract class ContourBlock extends WaterloggedCopycatBlock
	implements TransformableBlock, net.createcontour.compat.ItemUseTarget {

	protected ContourBlock(Properties pProperties) {
		super(pProperties);
	}

	@Override
	public Class<CopycatBlockEntity> getBlockEntityClass() {
		return CopycatBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CopycatBlockEntity> getBlockEntityType() {
		return ContourRegistries.CONTOUR_BE.get();
	}

	@Override
	public boolean canConnectTexturesToward(net.minecraft.world.level.BlockAndTintGetter level,
		BlockPos pos, BlockPos otherPos, BlockState state) {
		return false;
	}

	/** Acceptance: real registered non-air non-copycat non-entity block. */
	@Override
	public BlockState getAcceptedBlockState(Level pLevel, BlockPos pPos,
		ItemStack pItem, Direction pFace) {
		if (!(pItem.getItem() instanceof BlockItem blockItem))
			return null;
		BlockState candidate = blockItem.getBlock().defaultBlockState();
		return MaterialSafety.isPaintable(candidate) ? candidate : null;
	}

	/**
	 * Create reads only the first paint's light; bytes and panels can hold
	 * more than one. Shapes that glow by themselves
	 * (torch, lit lamp) keep doing so whatever they are painted with.
	 */
	@Override
	public int getLightEmission(BlockState state, BlockGetter level,
		BlockPos pos) {
		int own = Math.max(state.getLightEmission(),
			super.getLightEmission(state, level, pos));
		return level.getBlockEntity(pos) instanceof ContourBlockEntity be
			? Math.max(own, be.glow()) : own;
	}

	/** Host shape units carried by this block state (1 or 2 for doubles). */
	public int hostUnits(BlockState state) {
		return 1;
	}

	/**
	 * Whole material items billed for this state's paint and refunded
	 * per unit on break/repaint. Defaults to one item per host unit;
	 * layered shapes bill per full stack (ContourStackBlock).
	 */
	public int materialUnits(BlockState state) {
		return hostUnits(state);
	}

	// --- outline cache ---

	private final java.util.Map<BlockState, VoxelShape> outlines =
		new java.util.concurrent.ConcurrentHashMap<>();

	/**
	 * The outline built from a shape's pixel boxes, computed once per
	 * state. Shapes are dynamic (occupants may add to them), so vanilla
	 * asks for them on every collision check and ray cast.
	 */
	protected final VoxelShape cachedShape(BlockState state,
		java.util.function.Function<BlockState, List<float[]>> boxes) {
		return outlines.computeIfAbsent(state,
			s -> unionOf(boxes.apply(s)));
	}

	private static VoxelShape unionOf(List<float[]> boxes) {
		VoxelShape out = Shapes.empty();
		for (float[] b : boxes)
			out = Shapes.joinUnoptimized(out,
				Block.box(b[0], b[1], b[2], b[3], b[4], b[5]), BooleanOp.OR);
		return out.optimize();
	}

	/** The host outline plus every extra occupant sharing the cell. */
	protected static VoxelShape withExtras(VoxelShape host,
		BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof ContourBlockEntity be
			&& !be.getOccupants().isEmpty()
				? be.outlineWith(host, h -> Shapes.join(h,
					unionOf(be.extraFootprintBoxes()), BooleanOp.OR))
				: host;
	}

	private final java.util.Map<BlockState, VoxelShape> tallColliders =
		new java.util.concurrent.ConcurrentHashMap<>();

	/**
	 * The outline's footprint raised to one and a half blocks: what
	 * vanilla fences, walls and closed gates use so that nothing jumps
	 * over them.
	 */
	protected final VoxelShape tallCollision(BlockState state,
		BlockGetter level, BlockPos pos) {
		return tallColliders.computeIfAbsent(state, s -> {
			VoxelShape out = Shapes.empty();
			for (net.minecraft.world.phys.AABB b : s.getShape(level, pos)
				.toAabbs())
				out = Shapes.joinUnoptimized(out, Shapes.box(b.minX, 0,
					b.minZ, b.maxX, 1.5, b.maxZ), BooleanOp.OR);
			return out.optimize();
		});
	}

	// --- what mobs and contraptions make of a shape ---

	/** Highest surface a mob still walks over as if it were not there. */
	private static final double WALK_OVER = 3 / 16.0;

	/**
	 * Mobs treat a shape like vanilla treats slabs, stairs and fences:
	 * something to climb or walk around. Only flat plates and shapes
	 * without collision count as open ground. The vanilla default would
	 * send them straight through every partial block.
	 */
	@Override
	public boolean isPathfindable(BlockState state,
		net.minecraft.world.level.BlockGetter level, BlockPos pos,
		net.minecraft.world.level.pathfinder.PathComputationType type) {
		if (type == net.minecraft.world.level.pathfinder.PathComputationType.WATER)
			return state.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
		VoxelShape solid = state.getCollisionShape(
			net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
			BlockPos.ZERO);
		return solid.isEmpty()
			|| solid.max(Direction.Axis.Y) <= WALK_OVER;
	}

	/**
	 * Direction of the block this one hangs on, or null for a shape that
	 * stands by itself. Losing that block breaks the shape, and Create
	 * contraptions keep the two together.
	 */
	protected Direction mountSide(BlockState state) {
		return null;
	}

	/** Create's rule for picking up a neighbour; null leaves it to Create. */
	public Boolean attachedTowards(BlockState state, Direction dir) {
		Direction mount = mountSide(state);
		return mount == null ? null : dir == mount;
	}

	@Override
	public BlockState updateShape(BlockState state, Direction dir,
		BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
		BlockPos pos, BlockPos neighborPos) {
		if (dir == mountSide(state) && !state.canSurvive(level, pos))
			return net.minecraft.world.level.block.Blocks.AIR
				.defaultBlockState();
		return super.updateShape(state, dir, neighbor, level, pos,
			neighborPos);
	}

	// --- structure transforms ---

	/**
	 * Turns every directional property a shape can carry, so a shape is
	 * right on contraptions, trains and schematics without its own code.
	 * Shapes with other orientation properties (corners, edges, octants)
	 * override this.
	 */
	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return turned(state, rotation::rotate);
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return mirror == Mirror.NONE ? state : turned(state, mirror::mirror);
	}

	/**
	 * Create's contraption and schematic hook. Vertical-axis turns go
	 * through mirror and rotate like in vanilla; turns that tip a shape
	 * over (horizontal bearings) use every property that can follow.
	 */
	@Override
	public BlockState transform(BlockState state, StructureTransform transform) {
		BlockState out = transform.mirror == null ? state
			: state.mirror(transform.mirror);
		if (transform.rotation == null || transform.rotation == Rotation.NONE)
			return out;
		return transform.rotationAxis == Direction.Axis.Y
			? out.rotate(transform.rotation)
			: turned(out, transform::rotateFacing);
	}

	/**
	 * The state whose shape is this one's after every direction went
	 * through `turn`. A pose the shape cannot represent is left alone.
	 */
	protected BlockState turned(BlockState state,
		java.util.function.UnaryOperator<Direction> turn) {
		BlockState out = state;
		if (state.hasProperty(BlockStateProperties.FACING))
			out = out.setValue(BlockStateProperties.FACING,
				turn.apply(state.getValue(BlockStateProperties.FACING)));
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			Direction f = turn.apply(
				state.getValue(BlockStateProperties.HORIZONTAL_FACING));
			if (f.getAxis().isHorizontal())
				out = out.setValue(BlockStateProperties.HORIZONTAL_FACING, f);
		}
		if (state.hasProperty(BlockStateProperties.AXIS))
			out = out.setValue(BlockStateProperties.AXIS,
				turnedAxis(state.getValue(BlockStateProperties.AXIS), turn));
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
			Direction.Axis a = turnedAxis(
				state.getValue(BlockStateProperties.HORIZONTAL_AXIS), turn);
			if (a.isHorizontal())
				out = out.setValue(BlockStateProperties.HORIZONTAL_AXIS, a);
		}
		if (turn.apply(Direction.UP) == Direction.DOWN) {
			if (state.hasProperty(BlockStateProperties.HALF))
				out = out.cycle(BlockStateProperties.HALF);
			if (state.hasProperty(BlockStateProperties.SLAB_TYPE))
				out = switch (state.getValue(BlockStateProperties.SLAB_TYPE)) {
					case TOP -> out.setValue(BlockStateProperties.SLAB_TYPE,
						SlabType.BOTTOM);
					case BOTTOM -> out.setValue(BlockStateProperties.SLAB_TYPE,
						SlabType.TOP);
					default -> out;
				};
		}
		return out;
	}

	private static Direction.Axis turnedAxis(Direction.Axis axis,
		java.util.function.UnaryOperator<Direction> turn) {
		return turn.apply(Direction.get(Direction.AxisDirection.POSITIVE,
			axis)).getAxis();
	}

	// --- placement: suppress inherited offhand paint; MaterialPolicy owns it ---

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state,
		LivingEntity placer, ItemStack stack) {
		// Intentionally NOT calling CopycatBlock.setPlacedBy: its offhand
		// material application charges through the base private ledger,
		// bypassing MaterialPolicy. Painting at placement time is applied
		// authoritatively by ContourBlockItem.place() after setBlock.
		if (level.getBlockEntity(pos) instanceof ContourBlockEntity be)
			be.setCanonical(canonicalFacing(state), isTop(state));
	}

	protected Direction canonicalFacing(BlockState state) {
		return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
			? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
	}

	protected boolean isTop(BlockState state) {
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE))
			return state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.TOP;
		if (state.hasProperty(BlockStateProperties.HALF))
			return state.getValue(BlockStateProperties.HALF) == net.minecraft.world.level.block.state.properties.Half.TOP;
		return false;
	}

	// --- gestures ---

	/**
	 * useItemOn is fully owned (the base version would charge the private
	 * ledger and ignore consume config / paid refunds).
	 *
	 * Shape items never carry paint, so the only interaction here is a
	 * held material BlockItem painting this shape via MaterialPolicy.
	 * ContourBlockItems fall through to normal adjacent placement.
	 */
	@Override
	public ItemInteractionResult useItemOn(ItemStack stack, BlockState state,
		Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return hostPaintItemOn(stack, state, level, pos, player, hand, hit);
	}

	/**
	 * 1.20.1 entry point: replays the 1.21 useItemOn / useWithoutItem
	 * dispatch (see ItemUseTarget.bridgeUse). Replaces CopycatBlock.use,
	 * whose private-ledger paint path this class owns instead.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hit) {
		return net.createcontour.compat.ItemUseTarget.bridgeUse(this, state,
			level, pos, player, hand, hit);
	}

	/**
	 * The owned material-paint path (occupant #0). Split from useItemOn
	 * so multipart per-occupant targeting can delegate without
	 * re-entering a subclass's useItemOn override (virtual dispatch
	 * would recurse the occupant helpers forever).
	 */
	protected ItemInteractionResult hostPaintItemOn(ItemStack stack,
		BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		// Vanilla only checks this for placing, not for clicking a block.
		if (stack.getItem() instanceof ContourBlockItem
			|| !player.mayUseItemAt(pos, hit.getDirection(), stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide) {
			BlockState accepted = getAcceptedBlockState(level, pos, stack, hit.getDirection());
			if (accepted != null && level.getBlockEntity(pos) instanceof ContourBlockEntity be) {
				if (MaterialPolicy.paint(level, be, player, accepted))
					return ItemInteractionResult.sidedSuccess(false);
				return ItemInteractionResult.FAIL;
			}
		} else if (getAcceptedBlockState(level, pos, stack, hit.getDirection()) != null) {
			return ItemInteractionResult.sidedSuccess(true);
		}
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/**
	 * True when the held stack would only re-apply the material this
	 * shape already has (a no-op paint). Openable shapes treat such a
	 * click as a toggle, so a door still opens and closes while the
	 * builder holds the block it was painted with.
	 */
	protected boolean isSameMaterialClick(Level level, BlockPos pos,
		ItemStack stack, Direction face) {
		if (stack.isEmpty()
			|| !(level.getBlockEntity(pos) instanceof ContourBlockEntity be))
			return false;
		BlockState accepted = getAcceptedBlockState(level, pos, stack, face);
		return accepted != null && MaterialPolicy.sameBaseMaterial(
			be.getMaterial(), MaterialSafety.sanitize(accepted));
	}

	// --- issue #22: universal per-occupant paint targeting ---

	/**
	 * Unified occupant paint targeting (issue #22): the hit's local
	 * position is tested against EVERY extra occupant's footprint
	 * (extras first, so shared seams stay paintable); a miss falls
	 * through to the owned host-paint path (occupant #0 in blockstate).
	 * Kind-specific targeting survives only inside the record's own
	 * footprint().
	 */
	protected ItemInteractionResult useOccupantItemOn(ItemStack stack,
		BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof ContourBlockEntity be)
			|| be.getOccupants().isEmpty())
			return hostPaintItemOn(stack, state, level, pos, player, hand,
				hit);
		Vec3 local = hit.getLocation()
			.subtract(Vec3.atLowerCornerOf(pos));
		int idx = -1;
		var occ = be.getOccupants();
		for (int i = 0; i < occ.size(); i++) {
			if (PanelSlots.inBoxes(occ.get(i).footprint(), local)) {
				idx = i;
				break;
			}
		}
		if (idx < 0)
			return hostPaintItemOn(stack, state, level, pos, player, hand,
				hit);
		return paintOccupantAt(be, idx, stack, level, pos, player,
			hit.getDirection());
	}

	/**
	 * Board-cell paint targeting (issue #24 + #22): non-board extras
	 * on the cell win first (their interior volumes are the only
	 * reachable surface for them); then the board face under the click
	 * paints its own sheet. Boards have no host paint - the host
	 * material is never rendered or charged - so a miss paints
	 * nothing. A face flag without an occupant record (placer-set or
	 * malformed NBT) is healed with a neutral record so the sheet stays
	 * paintable.
	 */
	protected ItemInteractionResult useBoardOccupantItemOn(ItemStack stack,
		BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof ContourBlockEntity be)
			|| !player.mayUseItemAt(pos, hit.getDirection(), stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		Vec3 local = hit.getLocation()
			.subtract(Vec3.atLowerCornerOf(pos));
		var occ = be.getOccupants();
		for (int i = 0; i < occ.size(); i++) {
			if (occ.get(i).kind()
				== ContourBlockEntity.OccupantKind.BOARD)
				continue;
			if (PanelSlots.inBoxes(occ.get(i).footprint(), local))
				return paintOccupantAt(be, i, stack, level, pos, player,
					hit.getDirection());
		}
		Direction f = ContourBoardBlock.faceAtLocal(state, local,
			hit.getDirection());
		if (f == null)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level.isClientSide)
			return getAcceptedBlockState(level, pos, stack, hit.getDirection()) != null
				? ItemInteractionResult.sidedSuccess(true)
				: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		BlockState accepted = getAcceptedBlockState(level, pos, stack,
			hit.getDirection());
		if (accepted == null)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		int idx = be.boardOccupantIndex(f.ordinal());
		if (idx < 0) {
			be.addBoardOccupant(f.ordinal(), MaterialSafety.neutral(), 0);
			idx = be.boardOccupantIndex(f.ordinal());
		}
		if (idx < 0)
			return ItemInteractionResult.FAIL; // frozen: cannot heal/paint
		ContourBlockEntity.BoardOccupant o = be.getBoardOccupants().get(idx);
		final int target = idx;
		return paintExtraOccupant(accepted, player, o.material(), o.paid(),
			(mat, paid) -> be.paintBoardOccupant(target, mat, paid));
	}

	/** Paint the unified occupant at index idx (server + client echo). */
	private ItemInteractionResult paintOccupantAt(ContourBlockEntity be,
		int idx, ItemStack stack, Level level, BlockPos pos, Player player,
		Direction face) {
		if (!player.mayUseItemAt(pos, face, stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level.isClientSide)
			return getAcceptedBlockState(level, pos, stack, face) != null
				? ItemInteractionResult.sidedSuccess(true)
				: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		BlockState accepted = getAcceptedBlockState(level, pos, stack, face);
		if (accepted == null)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		ContourBlockEntity.Occupant o = be.getOccupants().get(idx);
		return paintExtraOccupant(accepted, player, o.material(), o.paid(),
			(mat, paid) -> be.paintOccupant(idx, mat, paid));
	}

	/**
	 * Reserve/replace/refund accounting for one extra occupant - the
	 * same economics ContourByteBlock applies per octant: consume-on
	 * charges one unit on material change, same-base repaint is free
	 * and keeps paid, and the replaced occupant's paid units refund.
	 */
	private ItemInteractionResult paintExtraOccupant(BlockState accepted,
		Player player, BlockState oldMat, int oldPaid,
		java.util.function.BiFunction<BlockState, Integer, Boolean> apply) {
		BlockState newMat = MaterialSafety.sanitize(accepted);
		boolean sameBase = oldMat != null && oldMat.getBlock() == newMat.getBlock();
		boolean creative = player.getAbilities().instabuild;
		boolean consume = net.createcontour.config.ContourConfig.consumeMaterial()
			&& !sameBase && !creative;
		MaterialPolicy.Reservation res = null;
		if (consume) {
			res = MaterialPolicy.reserve(player, newMat.getBlock().asItem(), 1);
			if (res == null) {
				MaterialPolicy.tellMissing(player, newMat, 1);
				return ItemInteractionResult.FAIL;
			}
		}
		apply.apply(newMat, consume ? 1 : (sameBase ? oldPaid : 0));
		if (!sameBase && oldPaid > 0 && oldMat != null
			&& !MaterialSafety.isNeutral(oldMat) && !creative) {
			ItemStack refund = new ItemStack(oldMat.getBlock().asItem(), oldPaid);
			if (!player.getInventory().add(refund))
				player.drop(refund, false);
		}
		return ItemInteractionResult.sidedSuccess(false);
	}

	// --- issue #36: texture gun targeting (sample / strip) ---

	/** Paint-tool target: the host material channel (occupant #0). */
	public static final int TARGET_HOST = -1;
	/** Paint-tool target: nothing paintable under the click. */
	public static final int TARGET_NONE = -2;

	/**
	 * The unified occupant index a paint tool aims at, mirroring the
	 * hand-paint targeting: an extra occupant whose footprint holds the
	 * hit wins, otherwise the host. Shapes with no extras always aim at
	 * the host. Boards override (face sheets, no host paint).
	 */
	protected int paintTarget(BlockState state, ContourBlockEntity be,
		BlockHitResult hit, BlockPos pos) {
		Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
		var occ = be.getOccupants();
		for (int i = 0; i < occ.size(); i++)
			if (PanelSlots.inBoxes(occ.get(i).footprint(), local))
				return i;
		return TARGET_HOST;
	}

	/**
	 * Where this block keeps its paint ledger. Double-height shapes
	 * (doors) keep it on the lower half; everything else on itself.
	 */
	protected BlockPos paintHostPos(BlockState state, BlockPos pos) {
		return pos;
	}

	/** The cell that owns this shape's items and paint (doors: lower). */
	public final BlockPos ledgerPos(BlockState state, BlockPos pos) {
		return paintHostPos(state, pos);
	}

	/** Hook after a paint tool changed the ledger at hostPos (doors sync). */
	public void afterPaintToolChange(Level level, BlockPos hostPos) {
	}

	/**
	 * The material under the click, for the texture gun's eyedropper:
	 * the targeted occupant's or host's material (the neutral sentinel
	 * when unpainted), or null when nothing paintable is there.
	 */
	@org.jetbrains.annotations.Nullable
	public BlockState materialAt(Level level, BlockPos pos, BlockState state,
		BlockHitResult hit) {
		BlockPos host = paintHostPos(state, pos);
		if (!(level.getBlockEntity(host) instanceof ContourBlockEntity be))
			return null;
		int t = paintTarget(state, be, hit, pos);
		if (t == TARGET_NONE)
			return null;
		if (t >= 0)
			return be.getOccupants().get(t).material();
		return be.getMaterial();
	}

	/**
	 * Texture-gun strip: return the targeted occupant or host to the
	 * neutral sentinel and refund its paid material items (survival).
	 * Server-side only; false when nothing painted was hit or the host
	 * is frozen.
	 */
	public boolean stripPaintAt(Level level, BlockPos pos, BlockState state,
		@org.jetbrains.annotations.Nullable Player player, BlockHitResult hit) {
		if (level.isClientSide)
			return false;
		BlockPos host = paintHostPos(state, pos);
		if (!(level.getBlockEntity(host) instanceof ContourBlockEntity be)
			|| be.isFrozen())
			return false;
		int t = paintTarget(state, be, hit, pos);
		boolean changed;
		if (t == TARGET_NONE) {
			changed = false;
		} else if (t >= 0) {
			ContourBlockEntity.Occupant o = be.getOccupants().get(t);
			if (o.material() == null || MaterialSafety.isNeutral(o.material()))
				return false;
			changed = be.paintOccupant(t, MaterialSafety.neutral(), 0);
			if (changed)
				MaterialPolicy.refundPaid(player, o.material(), o.paid());
		} else {
			changed = MaterialPolicy.strip(level, be, player);
		}
		if (changed)
			afterPaintToolChange(level, host);
		return changed;
	}

	// --- wrench: cycle family / sneak-wrench pick up ---

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return cycleWrenched(state, context);
	}

	/** Swaps the block for wrenchTarget, keeping its paint and ledger. */
	protected final InteractionResult cycleWrenched(BlockState state,
		UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (level.isClientSide)
			return InteractionResult.sidedSuccess(true); // client never mutates
		if (!(level.getBlockEntity(pos) instanceof ContourBlockEntity be) || be.isFrozen())
			return InteractionResult.PASS;
		BlockState newState = wrenchTarget(state, be);
		if (newState == null || !newState.is(state.getBlock())
			&& !ContourRules.isShapeAllowed(newState.getBlock()))
			return InteractionResult.PASS;
		// Doubled shapes never cycle across blocks or unit counts - the
		// per-unit ledger cap would change under the payload. Same-block
		// unit-preserving cycles (issue #21: facing rotation at a fixed
		// slope-layer SIZE) keep the cap and stay legal.
		if (hostUnits(state) > 1
			&& (newState.getBlock() != state.getBlock()
				|| hostUnits(newState) != hostUnits(state)))
			return InteractionResult.FAIL;
		// Atomic: snapshot the full serialized BE, setBlock, copy into the
		// new BE; rollback restores block AND owned fields.
		CompoundTag snap = be.saveWithFullMetadata();
		if (!level.setBlock(pos, newState, Block.UPDATE_ALL)) {
			level.setBlock(pos, state, Block.UPDATE_ALL);
			return InteractionResult.FAIL;
		}
		if (level.getBlockEntity(pos) instanceof ContourBlockEntity nbe) {
			nbe.load(snap);
			// owned refresh seam: NBT load does not fire afterOwnedMutation,
			// so re-set material to refresh aux light/model data
			nbe.setMaterial(nbe.getMaterial());
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		// Rollback: restore the original block AND its serialized fields.
		level.setBlock(pos, state, Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof ContourBlockEntity old) {
			old.load(snap);
			old.setMaterial(old.getMaterial()); // same owned refresh
		}
		return InteractionResult.FAIL;
	}

	/** Destination state carrying canonical orientation (if supported). */
	protected BlockState carryOrientation(BlockState state, Direction facing, boolean top) {
		return state;
	}

	/**
	 * What the wrench turns this state into: the family-chain default
	 * carries orientation into nextInFamily's default state, or null for
	 * no wrench action. Same-block property cycles (thickness, axis,
	 * position) override this and return a state of THIS block - the
	 * material/paid BE is preserved by the shared atomic swap.
	 */
	@org.jetbrains.annotations.Nullable
	protected BlockState wrenchTarget(BlockState state, ContourBlockEntity be) {
		Block next = nextInFamily();
		// Skip what the server turned off; around the whole family: no target.
		Block first = next;
		while (next instanceof ContourBlock shape
			&& !ContourRules.isShapeAllowed(next)) {
			next = shape.nextInFamily();
			if (next == this || next == first)
				return null;
		}
		if (next == null)
			return null;
		// Orientation is carried by the DESTINATION's rule (each shape
		// knows which of its own properties represents facing/top).
		return ((ContourBlock) next).carryOrientation(next.defaultBlockState()
			.setValue(WATERLOGGED, state.getValue(WATERLOGGED)),
			be.getFacing(), be.isTop());
	}

	protected abstract Block nextInFamily();

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (level.isClientSide)
			return InteractionResult.sidedSuccess(true);
		if (!(level.getBlockEntity(pos) instanceof ContourBlockEntity be))
			return InteractionResult.PASS;
		if (be.isFrozen())
			return InteractionResult.FAIL; // unknown future payload: no pickup yet
		if (player != null && !ToolAccess.mayBreak(level, player, pos, state))
			return InteractionResult.FAIL;
		List<ItemStack> drops = ledgerDrops(state, be);
		// Only hand out items AFTER the world removal is confirmed.
		if (!level.removeBlock(pos, false))
			return InteractionResult.FAIL;
		if (player != null && player.isCreative())
			return InteractionResult.SUCCESS; // like Create's own wrench
		for (ItemStack stack : drops)
			if (player == null || !player.getInventory().add(stack))
				popResource(level, pos, stack);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Drop rule: shape items are ALWAYS blank - paint lives on the
	 * world block only. Each host unit drops its blank shape item,
	 * and every paid unit additionally refunds one material item.
	 */
	public List<ItemStack> ledgerDrops(BlockState state, ContourBlockEntity be) {
		java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
		// issue #22 unified ledger: one blank per STATE host unit (byte
		// cube = 1, board shell = its face count...); every extra
		// occupant refunds its own kind's blank - EXCEPT board records
		// on a board host, whose sheets are already inside the face
		// count.
		for (int i = 0; i < hostUnits(state); i++)
			drops.add(new ItemStack(asItem()));
		boolean boardHost = state.getBlock() instanceof ContourBoardBlock;
		for (ContourBlockEntity.Occupant o : be.getOccupants()) {
			if (!(boardHost
				&& o.kind() == ContourBlockEntity.OccupantKind.BOARD))
				drops.add(new ItemStack(o.blankItem()));
			if (o.paid() > 0 && o.material() != null
				&& !MaterialSafety.isNeutral(o.material()))
				drops.add(new ItemStack(o.material().getBlock().asItem(),
					o.paid()));
		}
		BlockState material = be.getMaterial();
		int paid = be.getPaidUnits();
		if (paid > 0 && material != null && !MaterialSafety.isNeutral(material))
			drops.add(new ItemStack(material.getBlock().asItem(), paid));
		return drops;
	}

	// --- drops: blank shape items + material refund (see ledgerDrops) ---

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (entity instanceof ContourBlockEntity be && !be.isFrozen())
			return ledgerDrops(state, be);
		java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
		drops.add(new ItemStack(asItem(), hostUnits(state)));
		return drops;
	}

	/**
	 * Removal goes through IBE.onRemove (SmartBlockEntity.destroy +
	 * removeBlockEntity) WITHOUT CopycatBlock.onRemove's loose material
	 * pop - drops with ledger come from the loot path, not onRemove.
	 */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos,
		BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	/**
	 * Pick-block returns the blank shape item - items never carry
	 * paint, so a pick only ever yields the neutral frame.
	 */
	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target,
		net.minecraft.world.level.BlockGetter level, BlockPos pos, Player player) {
		return new ItemStack(asItem());
	}

	/**
	 * Merge requires same paint: the incoming material follows the full
	 * precedence (stored payload > offhand > neutral). Blank-held merges
	 * only onto an unpainted host; any material mismatch rejects so the
	 * click falls through to normal adjacent placement.
	 */
	/** "Same paint" = same FULL BlockState (block + every property). */
	static boolean sameFullState(BlockState a, BlockState b) {
		return a != null && b != null && a.getBlock() == b.getBlock()
			&& a.getValues().equals(b.getValues());
	}

	protected boolean sameMaterial(BlockPlaceContext ctx, BlockPos pos) {
		BlockState incoming = incomingMaterial(ctx);
		if (ctx.getLevel().getBlockEntity(pos) instanceof ContourBlockEntity be) {
			if (be.isFrozen())
				return false; // frozen future payloads never merge
			BlockState target = be.getMaterial();
			if (incoming == null)
				return MaterialSafety.isNeutral(target);
			return sameFullState(target, incoming);
		}
		return incoming == null;
	}

	public static BlockState incomingMaterial(BlockPlaceContext ctx) {
		return ContourBlockItem.resolveIncoming(ctx, ctx.getItemInHand(), ctx.getPlayer());
	}
}
