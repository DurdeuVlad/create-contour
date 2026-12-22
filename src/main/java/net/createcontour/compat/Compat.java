package net.createcontour.compat;

import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** Small 1.20.1 equivalents of 1.21 factory methods used across the mod. */
public final class Compat {

	private Compat() {
	}

	/** 1.21 net.createcontour.compat.Compat.rl. */
	public static ResourceLocation rl(String namespace, String path) {
		return new ResourceLocation(namespace, path);
	}

	/** 1.21 net.createcontour.compat.Compat.parse. */
	public static ResourceLocation parse(String id) {
		return new ResourceLocation(id);
	}

	/**
	 * Registry lookup for block/item decoding in BE NBT. 1.21's
	 * read/write receive a HolderLookup.Provider; 1.20.1's do not, and
	 * blocks and items are built-in registries, so the static lookup
	 * gives the same answers without needing a level.
	 */
	public static HolderLookup.Provider builtinLookup() {
		return Builtin.LOOKUP;
	}

	private static final class Builtin {
		static final HolderLookup.Provider LOOKUP = HolderLookup.Provider.create(Stream.of(
			BuiltInRegistries.BLOCK.asLookup(), BuiltInRegistries.ITEM.asLookup()));
	}
}
