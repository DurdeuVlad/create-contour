package net.createcontour.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.createcontour.CreateContour;
import net.createcontour.block.ContourDoorBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.blockentity.ContourSignBlockEntity;
import net.createcontour.network.SignTextPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.TickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Two real clients on one server, off unless started with
 * {@code -Dcreate_contour.twoPlayers=a} or {@code b}. Each takes turns to
 * change something and then waits to see what the other one changed.
 * tools/two_players.sh sets the scene and starts both.
 */
@EventBusSubscriber(modid = CreateContour.MOD_ID, value = Dist.CLIENT)
public final class ContourTwoPlayerCheck {

	private static final Logger LOG = LoggerFactory
		.getLogger(ContourTwoPlayerCheck.class);
	private static final String ROLE = System
		.getProperty("create_contour.twoPlayers", "");
	private static final int TIMEOUT_TICKS = 20 * 60;

	private static final BlockPos STAIRS = new BlockPos(0, -60, 0);
	private static final BlockPos SIGN = new BlockPos(1, -60, 0);
	private static final BlockPos DOOR = new BlockPos(2, -60, 0);

	private static int step;
	private static int waited;

	private ContourTwoPlayerCheck() {
	}

	@SubscribeEvent
	public static void onTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		Minecraft mc = Minecraft.getInstance();
		if (ROLE.isEmpty() || mc.player == null || mc.level == null
			|| step < 0)
			return;
		if (++waited > TIMEOUT_TICKS) {
			LOG.error("[contour-two-players] {} FAILED at step {}", ROLE, step);
			finish(mc);
			return;
		}
		if (ROLE.equals("a"))
			playerA(mc);
		else
			playerB(mc);
	}

	private static void playerA(Minecraft mc) {
		switch (step) {
			case 0 -> when("ready", () -> holds(mc, Items.OAK_PLANKS)
				&& paint(mc, null), () -> click(mc, STAIRS));
			case 1 -> when("sees the copper paint of b",
				() -> paint(mc, Blocks.COPPER_BLOCK),
				() -> net.createcontour.network.ContourNetwork.sendToServer(new SignTextPayload(SIGN,
					List.of("Hello b", "", "", ""))));
			case 2 -> when("sees the door b opened", () -> {
				var s = mc.level.getBlockState(DOOR);
				return s.getBlock() instanceof ContourDoorBlock
					&& s.getValue(ContourDoorBlock.OPEN);
			}, () -> finish(mc));
			default -> {
			}
		}
	}

	private static void playerB(Minecraft mc) {
		switch (step) {
			case 0 -> when("sees the oak paint of a",
				() -> holds(mc, Items.COPPER_BLOCK)
					&& paint(mc, Blocks.OAK_PLANKS), () -> click(mc, STAIRS));
			case 1 -> when("reads the sign a wrote", () -> mc.level
				.getBlockEntity(SIGN) instanceof ContourSignBlockEntity be
				&& be.getLine(0).equals("Hello b"), () -> {
					// Empty hand: a held block would paint the door.
					mc.player.getInventory().selected = 8;
					click(mc, DOOR);
				});
			case 2 -> when("done", () -> waited > 40, () -> finish(mc));
			default -> {
			}
		}
	}

	private static void when(String what, BooleanSupplier seen, Runnable then) {
		if (waited < 20 || !seen.getAsBoolean())
			return;
		LOG.info("[contour-two-players] {} {}", ROLE, what);
		step++;
		waited = 0;
		then.run();
	}

	private static boolean holds(Minecraft mc, Item item) {
		return mc.player.getMainHandItem().is(item);
	}

	/** Does this client show the stairs in that paint (null: any)? */
	private static boolean paint(Minecraft mc, Block paint) {
		return mc.level.getBlockEntity(STAIRS) instanceof ContourBlockEntity be
			&& (paint == null || be.getMaterial().is(paint));
	}

	private static void click(Minecraft mc, BlockPos pos) {
		mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static void finish(Minecraft mc) {
		if (step > 2)
			LOG.info("[contour-two-players] {} COMPLETE", ROLE);
		step = -1;
		mc.stop();
	}
}
