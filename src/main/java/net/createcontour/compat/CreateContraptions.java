package net.createcontour.compat;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.LeverMovingInteraction;
import com.simibubi.create.content.contraptions.behaviour.SimpleBlockMovingInteraction;
import com.simibubi.create.content.contraptions.behaviour.TrapdoorMovingInteraction;
import net.createcontour.block.ContourBlock;
import net.createcontour.block.ContourDoorBlock;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Tells Create how Contour shapes ride on trains, elevators and other
 * contraptions: mounted pieces travel with the block that holds them, and
 * doors, trapdoors and levers still answer to a click while moving. Fence
 * gates get theirs from the vanilla fence_gates tag.
 */
public final class CreateContraptions {

	private CreateContraptions() {
	}

	public static void register() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, dir) ->
			BlockMovementChecks.CheckResult.of(
				state.getBlock() instanceof ContourBlock shape
					? shape.attachedTowards(state, dir) : null));

		DoorInteraction door = new DoorInteraction();
		for (var block : new ContourDoorBlock[]{
			ContourRegistries.CONTOUR_DOOR.get(),
			ContourRegistries.CONTOUR_SLIDING_DOOR.get(),
			ContourRegistries.CONTOUR_FOLDING_DOOR.get()})
			MovingInteractionBehaviour.REGISTRY.register(block, door);
		MovingInteractionBehaviour.REGISTRY.register(
			ContourRegistries.CONTOUR_TRAPDOOR.get(),
			new TrapdoorMovingInteraction());
		MovingInteractionBehaviour.REGISTRY.register(
			ContourRegistries.CONTOUR_LEVER.get(),
			new LeverMovingInteraction());
	}

	/** Create's own door behaviour only accepts vanilla door classes. */
	private static final class DoorInteraction
		extends SimpleBlockMovingInteraction {

		@Override
		protected BlockState handle(Player player, Contraption contraption,
			BlockPos pos, BlockState state) {
			boolean open = !state.getValue(ContourDoorBlock.OPEN);
			BlockPos other = state.getValue(ContourDoorBlock.HALF)
				== DoubleBlockHalf.LOWER ? pos.above() : pos.below();
			StructureBlockInfo half = contraption.getBlocks().get(other);
			if (half != null && half.state().is(state.getBlock()))
				setContraptionBlockData(contraption.entity, other,
					new StructureBlockInfo(half.pos(), half.state()
						.setValue(ContourDoorBlock.OPEN, open), half.nbt()));
			if (player != null)
				playSound(player, open ? SoundEvents.WOODEN_DOOR_OPEN
					: SoundEvents.WOODEN_DOOR_CLOSE,
					player.level().random.nextFloat() * 0.1f + 0.9f);
			return state.setValue(ContourDoorBlock.OPEN, open);
		}

		@Override
		protected boolean updateColliders() {
			return true;
		}
	}
}
