package net.createcontour.compat;

import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 1.20.1 stand-in for 1.21's minecraft:custom_data item component.
 * On 1.20.1 the equivalent storage is the stack's own NBT tag, so the
 * Contour keys (placer shape, texture-gun paint, shape payload) live at
 * the root of ItemStack#getTag, which is where 1.21's custom_data
 * component data was migrated from in the first place.
 */
public final class CustomData {

	private final CompoundTag tag;

	private CustomData(CompoundTag tag) {
		this.tag = tag;
	}

	public static CustomData of(CompoundTag tag) {
		return new CustomData(tag.copy());
	}

	/** 1.21 stack.get(DataComponents.CUSTOM_DATA): null when absent. */
	@Nullable
	public static CustomData get(ItemStack stack) {
		CompoundTag t = stack.getTag();
		return t == null || t.isEmpty() ? null : new CustomData(t.copy());
	}

	/** 1.21 CustomData.update(CUSTOM_DATA, stack, fn). */
	public static void update(ItemStack stack, Consumer<CompoundTag> fn) {
		CompoundTag t = stack.getTag() == null ? new CompoundTag() : stack.getTag().copy();
		fn.accept(t);
		stack.setTag(t.isEmpty() ? null : t);
	}

	/** 1.21 stack.remove(DataComponents.CUSTOM_DATA). */
	public static void remove(ItemStack stack) {
		stack.setTag(null);
	}

	public CompoundTag copyTag() {
		return tag.copy();
	}

	public boolean contains(String key) {
		return tag.contains(key);
	}

	public boolean isEmpty() {
		return tag.isEmpty();
	}
}
