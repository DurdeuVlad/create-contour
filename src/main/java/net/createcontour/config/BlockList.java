package net.createcontour.config;

import net.createcontour.compat.Compat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * A config list of blocks: ids, #tags, modid:* and *. Parsed once per
 * change of the setting; tags are looked up when asked, so a datapack
 * reload counts at once.
 */
public final class BlockList {

	private final ForgeConfigSpec spec;
	private final ForgeConfigSpec.ConfigValue<List<? extends String>> setting;
	private final String defaultNamespace;
	private volatile Parsed parsed = Parsed.of(List.of(), "");

	private record Parsed(List<? extends String> source, boolean all,
		Set<String> namespaces, Set<ResourceLocation> ids,
		List<TagKey<Block>> tags) {

		static Parsed of(List<? extends String> source, String namespace) {
			boolean all = false;
			Set<String> namespaces = new HashSet<>();
			Set<ResourceLocation> ids = new HashSet<>();
			List<TagKey<Block>> tags = new ArrayList<>();
			for (String s : source) {
				if (s.equals("*"))
					all = true;
				else if (s.endsWith(":*"))
					namespaces.add(s.substring(0, s.length() - 2));
				else if (s.startsWith("#"))
					tags.add(tag(s, namespace));
				else
					ids.add(id(s, namespace));
			}
			return new Parsed(source, all, namespaces, ids, tags);
		}
	}

	BlockList(ForgeConfigSpec spec,
		ForgeConfigSpec.ConfigValue<List<? extends String>> setting,
		String defaultNamespace) {
		this.spec = spec;
		this.setting = setting;
		this.defaultNamespace = defaultNamespace;
	}

	public boolean contains(BlockState state) {
		if (!spec.isLoaded())
			return false; // no world open: nothing to restrict
		List<? extends String> now = setting.get();
		if (now.isEmpty())
			return false;
		Parsed p = parsed;
		if (p.source() != now)
			parsed = p = Parsed.of(now, defaultNamespace);
		if (p.all())
			return true;
		ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		if (p.ids().contains(id) || p.namespaces().contains(id.getNamespace()))
			return true;
		for (TagKey<Block> tag : p.tags())
			if (state.is(tag))
				return true;
		return false;
	}

	/** The entry with its namespace written out. */
	String normalize(String entry) {
		if (entry.endsWith("*") || entry.contains(":"))
			return entry;
		return entry.startsWith("#")
			? "#" + defaultNamespace + ":" + entry.substring(1)
			: defaultNamespace + ":" + entry;
	}

	/** Does the entry name anything that exists in this game? */
	boolean isKnown(String entry) {
		if (entry.equals("*"))
			return true;
		if (entry.endsWith(":*")) {
			String namespace = entry.substring(0, entry.length() - 2);
			return BuiltInRegistries.BLOCK.keySet().stream()
				.anyMatch(id -> id.getNamespace().equals(namespace));
		}
		return entry.startsWith("#")
			? BuiltInRegistries.BLOCK.getTag(tag(entry, defaultNamespace))
				.isPresent()
			: BuiltInRegistries.BLOCK.containsKey(id(entry, defaultNamespace));
	}

	private static TagKey<Block> tag(String entry, String namespace) {
		return TagKey.create(Registries.BLOCK,
			id(entry.substring(1), namespace));
	}

	private static ResourceLocation id(String entry, String namespace) {
		return entry.contains(":") ? Compat.parse(entry)
			: Compat.rl(namespace, entry);
	}
}
