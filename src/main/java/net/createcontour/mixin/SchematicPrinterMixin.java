package net.createcontour.mixin;

import com.simibubi.create.content.schematics.SchematicPrinter;
import net.createcontour.blockentity.ContourPaintable;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Create 6.0.8 for 1.20.1 prices the block it is about to print from a
 * blank block entity, so paint and extra pieces cost nothing and breaking
 * the print pays them out. Create's 1.21.1 line looks at the block in the
 * schematic instead; this does the same, for Contour's blocks only.
 */
@Mixin(value = SchematicPrinter.class, remap = false)
public abstract class SchematicPrinterMixin {

	@Shadow
	private SchematicLevel blockReader;

	@Shadow
	public abstract BlockPos getCurrentTarget();

	@ModifyArg(method = "getCurrentRequirement", index = 1, at = @At(
		value = "INVOKE",
		target = "Lcom/simibubi/create/content/schematics/requirement/"
			+ "ItemRequirement;of(Lnet/minecraft/world/level/block/state/"
			+ "BlockState;Lnet/minecraft/world/level/block/entity/"
			+ "BlockEntity;)Lcom/simibubi/create/content/schematics/"
			+ "requirement/ItemRequirement;"))
	private BlockEntity contour$priceThePaintedBlock(BlockEntity blank) {
		if (!(blank instanceof ContourPaintable))
			return blank;
		BlockEntity planned = blockReader.getBlockEntity(getCurrentTarget());
		return planned != null ? planned : blank;
	}
}
