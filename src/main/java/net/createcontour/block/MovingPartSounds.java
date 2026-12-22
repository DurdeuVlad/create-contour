package net.createcontour.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.gameevent.GameEvent;

/** What doors, trapdoors and gates sound like when they move. */
final class MovingPartSounds {

	private MovingPartSounds() {
	}

	static void door(Level level, BlockPos pos, Entity who, boolean iron,
		boolean open) {
		BlockSetType set = iron ? BlockSetType.IRON : BlockSetType.OAK;
		play(level, pos, who, open ? set.doorOpen() : set.doorClose(), open);
	}

	static void trapdoor(Level level, BlockPos pos, Entity who, boolean iron,
		boolean open) {
		BlockSetType set = iron ? BlockSetType.IRON : BlockSetType.OAK;
		play(level, pos, who, open ? set.trapdoorOpen() : set.trapdoorClose(),
			open);
	}

	static void gate(Level level, BlockPos pos, Entity who, boolean open) {
		play(level, pos, who, open ? WoodType.OAK.fenceGateOpen()
			: WoodType.OAK.fenceGateClose(), open);
	}

	/** Server side; everyone near hears it, and sculk sensors feel it. */
	private static void play(Level level, BlockPos pos, Entity who,
		SoundEvent sound, boolean open) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 1f,
			level.getRandom().nextFloat() * 0.1f + 0.9f);
		level.gameEvent(who, open ? GameEvent.BLOCK_OPEN
			: GameEvent.BLOCK_CLOSE, pos);
	}
}
