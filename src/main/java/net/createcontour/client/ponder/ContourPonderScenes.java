package net.createcontour.client.ponder;

import com.simibubi.create.Create;
import net.createcontour.block.ContourLayersBlock;
import net.createcontour.block.ContourStairsBlock;
import net.createcontour.blockentity.ContourBlockEntity;
import net.createcontour.registry.ContourRegistries;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Contour tutorial scenes. World content lives in
 * assets/create_contour/ponder/*.nbt; dynamic demonstrations place and
 * mutate blocks through the scene instructions.
 */
public final class ContourPonderScenes {

	private ContourPonderScenes() {
	}

	/** "Using the Contour Placer": configure, place, and swoop. */
	public static void placer(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("placer", "Using the Contour Placer");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		scene.idle(5);
		scene.world().showSection(util.select().everywhere(), Direction.DOWN);
		scene.idle(20);

		ItemStack placer = new ItemStack(ContourRegistries.CONTOUR_PLACER.get());
		ItemStack blank = new ItemStack(ContourRegistries.CONTOUR_BLANK_ITEM.get());
		ItemStack oak = new ItemStack(Items.OAK_PLANKS);
		BlockPos spot = util.grid().at(2, 1, 2);
		Vec3 spotTop = util.vector().topOf(spot);
		Vec3 above = util.vector().of(2.5, 3.4, 2.5);

		scene.overlay().showText(60)
			.text("The Contour Placer places any Contour shape using Contour Blanks as feedstock")
			.attachKeyFrame().placeNearTarget().pointAt(above);
		scene.world().createItemEntity(above, Vec3.ZERO, placer);
		scene.idle(70);

		scene.overlay().showText(50)
			.text("Hold it, sneak, and right-click to choose a shape on the rear screen")
			.attachKeyFrame().placeNearTarget().pointAt(util.vector().of(2.5, 2.6, 2.5));
		scene.overlay().showControls(util.vector().of(2.5, 2.7, 2.5), Pointing.LEFT, 50)
			.whileSneaking().rightClick().withItem(placer);
		scene.idle(60);

		scene.overlay().showText(50)
			.text("Each placement consumes one Contour Blank in survival")
			.attachKeyFrame().placeNearTarget().pointAt(spotTop);
		scene.overlay().showControls(util.vector().of(1.5, 2.6, 1.5), Pointing.RIGHT, 50)
			.withItem(blank);
		scene.idle(55);

		scene.overlay().showControls(spotTop, Pointing.DOWN, 40)
			.leftClick().withItem(placer);
		scene.idle(15);
		scene.world().setBlock(spot,
			ContourRegistries.CONTOUR_SLAB.get().defaultBlockState(), true);
		scene.world().modifyBlockEntity(spot, ContourBlockEntity.class, be -> {
			be.setMaterial(Blocks.OAK_PLANKS.defaultBlockState());
			be.setPaidUnits(1);
		});
		scene.effects().indicateSuccess(spot);
		scene.overlay().showText(60)
			.text("Left-click places the configured shape; a copied material is charged like normal")
			.attachKeyFrame().placeNearTarget().pointAt(spotTop);
		scene.idle(75);

		scene.overlay().showControls(util.vector().blockSurface(spot, Direction.UP),
			Pointing.UP, 40).rightClick().withItem(placer);
		scene.idle(15);
		scene.world().destroyBlock(spot);
		scene.world().createItemEntity(spotTop, new Vec3(-0.1, 0.2, -0.05), blank);
		scene.world().createItemEntity(spotTop, new Vec3(0.1, 0.2, 0.05), oak);
		scene.overlay().showText(65)
			.text("Right-click a Contour shape to swoop it back into feedstock plus its material")
			.attachKeyFrame().placeNearTarget().pointAt(spotTop);
		scene.idle(80);
		scene.markAsFinished();
	}

	/** "Painting Contour shapes": block, texture gun and wrench. */
	public static void painting(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("painting", "Painting Contour shapes");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		scene.idle(10);

		ItemStack gun = new ItemStack(
			ContourRegistries.CONTOUR_TEXTURE_GUN.get());
		ItemStack oak = new ItemStack(Items.OAK_PLANKS);
		BlockPos stairs = util.grid().at(1, 1, 2);
		BlockPos copper = util.grid().at(3, 1, 2);
		Vec3 top = util.vector().topOf(stairs);

		scene.world().showSection(util.select().layer(1), Direction.DOWN);
		scene.world().setBlock(stairs, ContourRegistries.CONTOUR_STAIRS.get()
			.defaultBlockState(), false);
		scene.idle(15);
		scene.overlay().showText(50)
			.text("Contour shapes start out plain")
			.attachKeyFrame().placeNearTarget().pointAt(top);
		scene.idle(60);

		scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick()
			.withItem(oak);
		scene.idle(10);
		paint(scene, util, stairs, Blocks.OAK_PLANKS.defaultBlockState());
		scene.overlay().showText(70)
			.text("Right-click one with a block and it takes on that block's look")
			.attachKeyFrame().placeNearTarget().pointAt(top);
		scene.idle(80);
		scene.overlay().showText(70)
			.text("In survival this uses the block up. You get it back when you repaint or break the shape")
			.placeNearTarget().pointAt(top);
		scene.idle(80);

		scene.world().setBlock(copper, Blocks.COPPER_BLOCK.defaultBlockState(),
			false);
		scene.idle(10);
		scene.overlay().showControls(util.vector().topOf(copper),
			Pointing.DOWN, 45).whileSneaking().rightClick().withItem(gun);
		scene.overlay().showText(60)
			.text("Sneak and right-click any block with the Contour Texture Gun to load its look")
			.attachKeyFrame().placeNearTarget()
			.pointAt(util.vector().topOf(copper));
		scene.idle(70);
		scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick()
			.withItem(gun);
		scene.idle(10);
		paint(scene, util, stairs, Blocks.COPPER_BLOCK.defaultBlockState());
		scene.world().createItemEntity(top, new Vec3(-0.1, 0.2, 0), oak);
		scene.overlay().showText(60)
			.text("Then right-click shapes to repaint them")
			.placeNearTarget().pointAt(top);
		scene.idle(70);

		scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(
				BuiltInRegistries.ITEM.get(Create.asResource("wrench"))));
		scene.idle(10);
		scene.world().modifyBlock(stairs, s -> s.setValue(
			ContourStairsBlock.FACING, Direction.EAST), false);
		scene.overlay().showText(60)
			.text("A Wrench turns a shape. Sneak with it to pick the shape up")
			.attachKeyFrame().placeNearTarget().pointAt(top);
		scene.idle(70);
		scene.markAsFinished();
	}

	/** "Shapes that share a block": bytes, panels and layers. */
	public static void combining(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("combining", "Shapes that share a block");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		scene.idle(10);

		BlockPos bytes = util.grid().at(1, 1, 2);
		BlockPos layers = util.grid().at(3, 1, 2);
		Vec3 bytesTop = util.vector().topOf(bytes);
		Vec3 layersTop = util.vector().centerOf(layers);
		scene.world().showSection(util.select().layer(1), Direction.DOWN);
		scene.idle(5);

		scene.world().setBlock(bytes, ContourRegistries.CONTOUR_BYTE.get()
			.defaultBlockState(), true);
		paint(scene, util, bytes, Blocks.OAK_PLANKS.defaultBlockState());
		scene.idle(10);
		scene.overlay().showText(60)
			.text("Bytes, panels, panes and boards only fill part of their block")
			.attachKeyFrame().placeNearTarget().pointAt(bytesTop);
		scene.idle(70);
		BlockState[] mats = {Blocks.COPPER_BLOCK.defaultBlockState(),
			Blocks.STONE_BRICKS.defaultBlockState(),
			Blocks.WHITE_CONCRETE.defaultBlockState()};
		for (int i = 0; i < mats.length; i++) {
			BlockState mat = mats[i];
			scene.world().modifyBlockEntity(bytes, ContourBlockEntity.class,
				be -> {
					for (int o = 0; o < 8; o++)
						if (be.canMergeOccupant(ContourBlockEntity
							.OccupantKind.BYTE, o)) {
							be.addByteOccupant(o, mat, 1);
							return;
						}
				});
			redraw(scene, util, bytes);
			scene.idle(10);
		}
		scene.overlay().showText(70)
			.text("Click the free space to add more pieces. Each one keeps its own look")
			.attachKeyFrame().placeNearTarget().pointAt(bytesTop);
		scene.idle(80);

		scene.world().setBlock(layers, ContourRegistries.CONTOUR_LAYERS.get()
			.defaultBlockState(), true);
		paint(scene, util, layers, Blocks.STONE_BRICKS.defaultBlockState());
		scene.idle(10);
		for (int n = 2; n <= 5; n++) {
			int size = n;
			scene.world().modifyBlock(layers, s -> s.setValue(
				ContourLayersBlock.LAYERS, size), false);
			scene.idle(7);
		}
		scene.overlay().showText(70)
			.text("Layers, slices and slope layers grow when you click them with another one")
			.attachKeyFrame().placeNearTarget().pointAt(layersTop);
		scene.idle(80);
		scene.markAsFinished();
	}

	private static void paint(SceneBuilder scene, SceneBuildingUtil util,
		BlockPos pos, BlockState look) {
		scene.world().modifyBlockEntity(pos, ContourBlockEntity.class,
			be -> be.setMaterial(look));
		redraw(scene, util, pos);
	}

	/** Paint lives in the block entity, so ask for a new mesh. */
	private static void redraw(SceneBuilder scene, SceneBuildingUtil util,
		BlockPos pos) {
		scene.world().modifyBlockEntityNBT(util.select().position(pos),
			ContourBlockEntity.class, tag -> {
			}, true);
	}
}
