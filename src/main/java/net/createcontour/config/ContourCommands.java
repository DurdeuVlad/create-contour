package net.createcontour.config;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.function.Function;
import java.util.stream.StreamSupport;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.event.RegisterCommandsEvent;

/**
 * /contour config: read and change the server settings from chat, the
 * console or a command block. Every change is saved at once.
 */
public final class ContourCommands {

	private static final SuggestionProvider<CommandSourceStack> KEYS =
		(ctx, builder) -> SharedSuggestionProvider.suggest(
			StreamSupport.stream(ConfigKeys.all().spliterator(), false)
				.map(ConfigKeys.Key::name), builder);
	private static final SuggestionProvider<CommandSourceStack> LISTS =
		(ctx, builder) -> SharedSuggestionProvider.suggest(
			StreamSupport.stream(ConfigKeys.all().spliterator(), false)
				.filter(ConfigKeys.Key::isList).map(ConfigKeys.Key::name),
			builder);

	private ContourCommands() {
	}

	/** Something done to a setting; false when nothing had to change. */
	private interface Change {
		boolean apply(ConfigKeys.Key key) throws ConfigKeys.Rejected;
	}

	public static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("contour")
			.requires(ContourPermissions::mayConfigure)
			.then(Commands.literal("config")
				.executes(ctx -> list(ctx.getSource()))
				.then(Commands.literal("get")
					.then(Commands.argument("key", StringArgumentType.word())
						.suggests(KEYS)
						.executes(ContourCommands::get)))
				.then(Commands.literal("set")
					.then(Commands.argument("key", StringArgumentType.word())
						.suggests(KEYS)
						.then(Commands.argument("value",
							StringArgumentType.greedyString())
							.suggests(values(ConfigKeys.Key::suggestions))
							.executes(ctx -> change(ctx, key -> {
								key.set(text(ctx, "value"));
								return true;
							})))))
				.then(Commands.literal("reset")
					.then(Commands.argument("key", StringArgumentType.word())
						.suggests(KEYS)
						.executes(ctx -> change(ctx, key -> {
							key.reset();
							return true;
						}))))
				.then(Commands.literal("add")
					.then(Commands.argument("key", StringArgumentType.word())
						.suggests(LISTS)
						.then(Commands.argument("entry",
							StringArgumentType.greedyString())
							.suggests(values(ConfigKeys.Key::knownEntries))
							.executes(ctx -> changeList(ctx,
								key -> key.add(text(ctx, "entry")))))))
				.then(Commands.literal("remove")
					.then(Commands.argument("key", StringArgumentType.word())
						.suggests(LISTS)
						.then(Commands.argument("entry",
							StringArgumentType.greedyString())
							.suggests(values(ConfigKeys.Key::entries))
							.executes(ctx -> changeList(ctx,
								key -> key.remove(text(ctx, "entry")))))))));
	}

	private static SuggestionProvider<CommandSourceStack> values(
		Function<ConfigKeys.Key, List<String>> from) {
		return (ctx, builder) -> {
			ConfigKeys.Key key = ConfigKeys.find(text(ctx, "key"));
			return key == null ? builder.buildFuture()
				: SharedSuggestionProvider.suggest(from.apply(key), builder);
		};
	}

	private static String text(CommandContext<CommandSourceStack> ctx,
		String argument) {
		return StringArgumentType.getString(ctx, argument);
	}

	private static MutableComponent say(String key, Object... args) {
		return Component.translatable("create_contour.config." + key, args);
	}

	private static int list(CommandSourceStack source) {
		source.sendSuccess(() -> say("title").withStyle(ChatFormatting.GOLD), false);
		String group = "";
		int count = 0;
		for (ConfigKeys.Key key : ConfigKeys.all()) {
			if (!key.group().equals(group)) {
				group = key.group();
				String header = "[" + group + "]";
				source.sendSuccess(() -> Component.literal(header)
					.withStyle(ChatFormatting.GRAY), false);
			}
			source.sendSuccess(() -> line(key), false);
			count++;
		}
		source.sendSuccess(() -> say("hint").withStyle(ChatFormatting.GRAY), false);
		return count;
	}

	/** Hover explains the setting, a click starts the command for it. */
	private static MutableComponent line(ConfigKeys.Key key) {
		MutableComponent line = Component.literal(key.name() + " = ")
			.append(Component.literal(key.current()).withStyle(key.isDefault()
				? ChatFormatting.WHITE : ChatFormatting.YELLOW));
		if (!key.isDefault())
			line.append(" ").append(say("changed", key.standard())
				.withStyle(ChatFormatting.GRAY));
		return line.withStyle(s -> s
			.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
				Component.literal(key.comment())))
			.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND,
				"/contour config " + (key.isList() ? "add " : "set ")
					+ key.name() + " ")));
	}

	private static ConfigKeys.Key key(CommandContext<CommandSourceStack> ctx) {
		ConfigKeys.Key key = ConfigKeys.find(text(ctx, "key"));
		if (key == null)
			ctx.getSource().sendFailure(say("no_such_key", text(ctx, "key")));
		return key;
	}

	private static int get(CommandContext<CommandSourceStack> ctx) {
		ConfigKeys.Key key = key(ctx);
		if (key == null)
			return 0;
		ctx.getSource().sendSuccess(() -> line(key), false);
		ctx.getSource().sendSuccess(() -> Component.literal(key.comment())
			.withStyle(ChatFormatting.GRAY), false);
		return 1;
	}

	private static int changeList(CommandContext<CommandSourceStack> ctx,
		Change change) {
		ConfigKeys.Key key = key(ctx);
		if (key != null && !key.isList()) {
			ctx.getSource().sendFailure(say("not_a_list", key.name()));
			return 0;
		}
		return key == null ? 0 : change(ctx, change);
	}

	private static int change(CommandContext<CommandSourceStack> ctx,
		Change change) {
		CommandSourceStack source = ctx.getSource();
		ConfigKeys.Key key = key(ctx);
		if (key == null)
			return 0;
		ConfigSync.FILE.refresh();
		String before = key.current();
		try {
			if (!change.apply(key) || key.current().equals(before)) {
				source.sendSuccess(() -> say("unchanged", key.name(), before),
					false);
				return 1;
			}
		} catch (ConfigKeys.Rejected e) {
			source.sendFailure(e.reason());
			return 0;
		}
		key.save();
		source.sendSuccess(() -> say("set", key.name(), before, key.current()),
			true);
		return 1;
	}
}
