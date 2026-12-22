package net.createcontour.gametest;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.DiscoveredPath;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** Every shape takes one real train from a station to the next. */
@net.neoforged.neoforge.gametest.GameTestHolder("create_contour")
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public class ContourTrainGameTests {

	/** Above the terrain and the other tests, which share this world. */
	private static final int HEIGHT = 200;
	private static final int REACH = 70;
	private static final int STATION_GAP = 40;
	private static final int DECK_WIDTH = 5;

	private static Block create(String name) {
		return BuiltInRegistries.BLOCK.get(ResourceLocation
			.fromNamespaceAndPath("create", name));
	}

	/**
	 * Track joins the rail network on its first tick, which a chunk that
	 * is still loading puts off. Track that joins later rebuilds the
	 * network under the train, which then forgets where it was going.
	 */
	private static boolean railsReady(ServerLevel level, BlockPos middle) {
		for (int z = -REACH; z <= REACH; z++)
			if (level.getBlockTicks().hasScheduledTick(
				middle.offset(0, 0, z), create("track")))
				return false;
		return true;
	}

	private static StationBlockEntity station(ServerLevel level, BlockPos track) {
		BlockPos at = track.east(4);
		level.setBlock(at, create("track_station").defaultBlockState(), 3);
		StationBlockEntity be = (StationBlockEntity) level.getBlockEntity(at);
		CompoundTag tag = be.saveWithFullMetadata(level.registryAccess());
		tag.putUUID("Id", UUID.randomUUID());
		tag.put("TargetTrack", NbtUtils.writeBlockPos(track.subtract(at)));
		tag.putBoolean("TargetDirection", true);
		tag.putBoolean("Ortho", false);
		be.loadWithComponents(tag, level.registryAccess());
		be.setChanged();
		return be;
	}

	private static final class Ride {
		int phase;
		String result = "";
		StationBlockEntity start;
		final List<StationBlockEntity> ends = new ArrayList<>();
		StationBlockEntity end;
		Train train;
		final Map<BlockPos, String> cargo = new LinkedHashMap<>();
	}

	private static void loadCargo(ServerLevel level, BlockPos bogey, Ride ride) {
		int rows = ContourShapeDeck.rows(DECK_WIDTH, 2);
		BlockPos corner = bogey.offset(-DECK_WIDTH / 2, 1, -rows / 2);
		List<BlockPos> placed = ContourShapeDeck.build(level, corner,
			DECK_WIDTH, 2, Blocks.SLIME_BLOCK);
		// Two drivers' seats, one for each way.
		for (int i = 0; i < 2; i++)
			level.setBlock(ContourShapeDeck.place(corner, DECK_WIDTH,
				rows * DECK_WIDTH - 1 - i), create("controls")
				.defaultBlockState().setValue(
					BlockStateProperties.HORIZONTAL_FACING,
					i == 0 ? Direction.NORTH : Direction.SOUTH), 2);
		for (BlockPos at : placed)
			ride.cargo.put(at.subtract(ride.start.edgePoint.getGlobalPosition()),
				ContourShapeDeck.describe(level, at));
	}

	private static void check(boolean ok, String why) {
		if (!ok)
			throw new GameTestAssertException(why);
	}

	/** One step per tick; throws until the journey is over. */
	private static void drive(GameTestHelper h, Ride ride, BlockPos middle) {
		ServerLevel level = h.getLevel();
		switch (ride.phase) {
			case 0 -> {
				for (int z = -REACH; z <= REACH; z++) {
					ChunkPos c = new ChunkPos(middle.offset(0, 0, z));
					for (int x = -1; x <= 1; x++)
						level.setChunkForced(c.x + x, c.z, true);
				}
				for (int z = -REACH; z <= REACH; z++)
					level.setBlock(middle.offset(0, 0, z), create("track")
						.defaultBlockState().setValue(TrackBlock.SHAPE,
							TrackShape.ZO), 3);
				ride.phase++;
			}
			case 1 -> {
				if (h.getTick() < 40 || !railsReady(level, middle))
					break;
				ride.start = station(level, middle);
				ride.ends.add(station(level, middle.north(STATION_GAP)));
				ride.ends.add(station(level, middle.south(STATION_GAP)));
				ride.phase++;
			}
			case 2 -> {
				check(ride.start.getStation() != null
					&& ride.ends.stream().allMatch(e -> e.getStation() != null),
					"stations are not on the track");
				check(ride.start.tryEnterAssemblyMode(), "no assembly mode");
				level.setBlock(ride.start.getBlockPos(), ride.start
					.getBlockState().setValue(com.simibubi.create.content.trains
						.station.StationBlock.ASSEMBLING, true), 3);
				ride.start.refreshAssemblyInfo();
				var builder = h.makeMockPlayer(GameType.CREATIVE);
				BlockPos bogey = null;
				for (int d = 0; d < 4 && bogey == null; d++)
					for (Direction side : List.of(Direction.NORTH,
						Direction.SOUTH)) {
						BlockPos at = middle.relative(side, d);
						BlockState track = level.getBlockState(at);
						if (track.getBlock() instanceof TrackBlock t
							&& ride.start.trackClicked(builder,
								InteractionHand.MAIN_HAND, t, track, at)
							&& !level.getBlockState(at.above()).isAir()) {
							bogey = at.above();
							break;
						}
					}
				if (bogey == null) {
					ride.phase = -1;
					ride.result = "the station accepts no bogey";
					break;
				}
				loadCargo(level, bogey, ride);
				ride.start.assemble(UUID.randomUUID());
				ride.phase++;
			}
			case 3 -> {
				var here = ride.start.getStation();
				check(here != null && here.getPresentTrain() != null,
					"no train was assembled");
				ride.train = here.getPresentTrain();
				for (var end : ride.ends) {
					DiscoveredPath path = ride.train.navigation
						.findPathTo(end.getStation(), -1);
					if (path != null) {
						ride.end = end;
						ride.train.navigation.startNavigation(path);
						break;
					}
				}
				check(ride.end != null, "no way to another station");
				ride.phase++;
			}
			case 4 -> {
				check(ride.train.getCurrentStation() == ride.end.getStation(),
					"the train never arrived, speed " + ride.train.speed);
				BlockPos track = ride.end.edgePoint.getGlobalPosition();
				check(ride.train.disassemble(ride.end.getAssemblyDirection(),
					track.above()), "the train could not be taken apart");
				List<String> wrong = new ArrayList<>();
				ride.cargo.forEach((offset, was) -> {
					String is = ContourShapeDeck.describe(level, track.offset(offset));
					if (!is.equals(was))
						wrong.add(was + " became " + is);
				});
				for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class,
					new AABB(track).inflate(30)))
					wrong.add("dropped " + e.getItem());
				if (ride.cargo.size() < 100)
					wrong.add("only " + ride.cargo.size() + " blocks on board");
				ride.phase++;
				ride.result = wrong.isEmpty() ? "" : wrong.size() + " wrong: "
					+ wrong.stream().limit(8).toList();
				com.mojang.logging.LogUtils.getLogger().info(
					"[contour-train] {} blocks rode {} blocks to {} {}",
					ride.cargo.size(), track.distManhattan(middle), track,
					ride.result);
			}
			default -> {
				// succeedWhen tries again after a failure, so it is kept.
				check(ride.result.isEmpty(), ride.result);
				return;
			}
		}
		throw new GameTestAssertException("phase " + ride.phase);
	}

	@GameTest(template = "test_empty", timeoutTicks = 12000)
	public void everyShapeTakesTheTrain(GameTestHelper h) {
		Ride ride = new Ride();
		BlockPos middle = h.absolutePos(new BlockPos(2, 0, 2)).atY(HEIGHT);
		h.succeedWhen(() -> drive(h, ride, middle));
	}
}
