package net.createcontour.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.createcontour.item.ContourBlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Every server setting by its full name ("placer.enabled"), read from the
 * spec itself so the file and /contour config can't drift apart.
 */
public final class ConfigKeys {

	private static final Map<String, Key> KEYS = new LinkedHashMap<>();

	static {
		// Top-level settings first, sections after them, like in the file.
		collect(ContourConfig.SERVER_SPEC.getValues(), false);
		collect(ContourConfig.SERVER_SPEC.getValues(), true);
	}

	private ConfigKeys() {
	}

	private static void collect(UnmodifiableConfig level, boolean sections) {
		for (Object o : level.valueMap().values())
			if (o instanceof ModConfigSpec.ConfigValue<?> value) {
				if (!sections)
					add(value);
			} else if (sections && o instanceof UnmodifiableConfig section) {
				collect(section, false);
				collect(section, true);
			}
	}

	private static <T> void add(ModConfigSpec.ConfigValue<T> value) {
		Key key = new Key(value);
		KEYS.put(key.name(), key);
	}

	public static Iterable<Key> all() {
		return KEYS.values();
	}

	/** By name, upper or lower case; null when there is no such setting. */
	@Nullable
	public static Key find(String name) {
		for (Key key : KEYS.values())
			if (key.name().equalsIgnoreCase(name))
				return key;
		return null;
	}

	/** A value a player typed that a setting can't take, and why. */
	public static final class Rejected extends Exception {
		private final transient Component reason;

		Rejected(String key, Object... args) {
			super(key, null, false, false);
			reason = Component.translatable("create_contour.config." + key, args);
		}

		public Component reason() {
			return reason;
		}
	}

	/** One setting. Changes stay in memory until {@link #save}. */
	public static final class Key {

		private final ModConfigSpec.ConfigValue<Object> value;
		private final Object fallback;

		@SuppressWarnings("unchecked")
		private Key(ModConfigSpec.ConfigValue<?> value) {
			this.value = (ModConfigSpec.ConfigValue<Object>) value;
			this.fallback = value.getDefault();
		}

		public String name() {
			return String.join(".", value.getPath());
		}

		/** The section it is in, empty for the settings above them. */
		public String group() {
			return value.getPath().size() > 1 ? value.getPath().get(0) : "";
		}

		public String comment() {
			String comment = ContourConfig.SERVER_SPEC.getSpec()
				.<ModConfigSpec.ValueSpec>get(value.getPath()).getComment();
			// The spec adds default and range lines; the command shows both
			// in its own words.
			return comment == null ? "" : comment.lines()
				.map(String::strip)
				.filter(l -> !l.startsWith("Default:") && !l.startsWith("Range:")
					&& !l.startsWith("Allowed Values:"))
				.collect(Collectors.joining(" "));
		}

		public boolean isList() {
			return fallback instanceof List;
		}

		public boolean isDefault() {
			return value.get().equals(fallback);
		}

		public String current() {
			return show(value.get());
		}

		public String standard() {
			return show(fallback);
		}

		private static String show(Object o) {
			return o instanceof List<?> list ? "[" + list.stream()
				.map(String::valueOf).collect(Collectors.joining(", ")) + "]"
				: String.valueOf(o);
		}

		/** What may be typed, for tab completion. */
		public List<String> suggestions() {
			if (fallback instanceof Boolean)
				return List.of("true", "false");
			if (fallback instanceof Enum<?> e)
				return Arrays.stream(e.getDeclaringClass().getEnumConstants())
					.map(Object::toString).toList();
			return List.of(standard());
		}

		/** Entries that `add` can complete. */
		public List<String> knownEntries() {
			List<String> out = new ArrayList<>();
			if (!isList())
				return out;
			boolean shapes = blocks() == ContourRules.SHAPES;
			for (Block block : BuiltInRegistries.BLOCK)
				if (!shapes || isShape(block))
					out.add(BuiltInRegistries.BLOCK.getKey(block).toString());
			BuiltInRegistries.BLOCK.getTagNames()
				.forEach(tag -> out.add("#" + tag.location()));
			return out;
		}

		/** Text form that {@link #parse} reads back, for the sync packet. */
		String write() {
			return value.get() instanceof List<?> list ? list.stream()
				.map(String::valueOf).collect(Collectors.joining(" "))
				: String.valueOf(value.get());
		}

		private Object parse(String raw) throws Rejected {
			String text = raw.strip();
			Object out;
			if (fallback instanceof Boolean) {
				if (!text.equalsIgnoreCase("true") && !text.equalsIgnoreCase("false"))
					throw new Rejected("not_boolean", text);
				out = Boolean.valueOf(text);
			} else if (fallback instanceof Integer) {
				try {
					out = Integer.valueOf(text);
				} catch (NumberFormatException e) {
					throw new Rejected("not_number", text);
				}
			} else if (fallback instanceof Enum<?> e) {
				out = null;
				for (Object option : e.getDeclaringClass().getEnumConstants())
					if (option.toString().equalsIgnoreCase(text))
						out = option;
				if (out == null)
					throw new Rejected("not_option", text,
						String.join(", ", suggestions()));
			} else {
				// [a, b], "a", "b" or a b: whatever reads like a list.
				var entries = new LinkedHashSet<String>();
				for (String s : text.toLowerCase(Locale.ROOT).split("[\\s,\"\\[\\]]+"))
					if (!s.isEmpty())
						entries.add(entry(s));
				out = List.copyOf(entries);
			}
			var spec = ContourConfig.SERVER_SPEC.getSpec()
				.<ModConfigSpec.ValueSpec>get(value.getPath());
			if (!spec.test(out))
				throw new Rejected("out_of_range", text,
					String.valueOf(spec.<Integer>getRange()));
			return out;
		}

		private String entry(String raw) throws Rejected {
			if (!ContourConfig.isEntry(raw))
				throw new Rejected("bad_entry", raw);
			return blocks().normalize(raw);
		}

		private BlockList blocks() {
			return value.getPath().equals(ContourConfig.DISABLED_SHAPES.getPath())
				? ContourRules.SHAPES : ContourRules.PAINTS;
		}

		/** Entries that name nothing, or no shape where one is needed. */
		List<String> unknownEntries(Object entries) {
			List<String> out = new ArrayList<>();
			if (entries instanceof List<?> list)
				for (Object o : list) {
					String s = blocks().normalize(String.valueOf(o));
					if (!blocks().isKnown(s) || blocks() == ContourRules.SHAPES
						&& !s.startsWith("#") && !s.endsWith("*")
						&& !isShape(BuiltInRegistries.BLOCK
							.get(ResourceLocation.parse(s))))
						out.add(s);
				}
			return out;
		}

		List<String> unknownEntries() {
			return unknownEntries(value.get());
		}

		private static boolean isShape(Block block) {
			return block.asItem() instanceof ContourBlockItem;
		}

		public void set(String raw) throws Rejected {
			Object parsed = parse(raw);
			List<String> unknown = unknownEntries(parsed);
			if (!unknown.isEmpty())
				throw new Rejected("unknown_entry", unknown.get(0));
			change(parsed);
		}

		/** From the sync packet: the server has already checked it. */
		void receive(String raw) throws Rejected {
			value.set(parse(raw));
		}

		public void reset() {
			change(fallback);
		}

		/** Adds one entry to a list; false when it is already there. */
		public boolean add(String raw) throws Rejected {
			String entry = entry(raw.strip().toLowerCase(Locale.ROOT));
			if (!unknownEntries(List.of(entry)).isEmpty())
				throw new Rejected("unknown_entry", entry);
			List<String> list = entries();
			if (list.contains(entry))
				return false;
			list.add(entry);
			change(List.copyOf(list));
			return true;
		}

		/** Removes one entry from a list; false when it isn't there. */
		public boolean remove(String raw) throws Rejected {
			List<String> list = entries();
			if (!list.remove(entry(raw.strip().toLowerCase(Locale.ROOT))))
				return false;
			change(List.copyOf(list));
			return true;
		}

		/** The list with every namespace written out. */
		public List<String> entries() {
			List<String> out = new ArrayList<>();
			if (value.get() instanceof List<?> list)
				for (Object o : list)
					out.add(blocks().normalize(String.valueOf(o)));
			return out;
		}

		private void change(Object changed) {
			RecentChanges.set(ContourConfig.SERVER_SPEC, value, changed);
		}

		/** Writes the file; that also tells every client. */
		public void save() {
			ContourConfig.SERVER_SPEC.save();
		}
	}
}
