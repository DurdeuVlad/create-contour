package net.createcontour.config;

import com.electronwill.nightconfig.core.ConfigFormat;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.core.io.WritingMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ConfigFileTypeHandler;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * A settings file that Forge 1.20.1 opens but doesn't watch. Its watcher
 * empties the settings while it reads them again, on a thread of its own.
 * If that happens while Forge adds missing settings to a file that it has
 * just copied from defaultconfigs, the settings a pack chose are taken for
 * missing too and go back to their defaults. {@link ConfigFile} takes in
 * edits instead, on the game thread.
 */
public final class ContourModConfig extends ModConfig {

	private static final ConfigFileTypeHandler UNWATCHED = new Unwatched();

	private ContourModConfig(Type type, ForgeConfigSpec spec,
			ModContainer container) {
		super(type, spec, container);
	}

	public static void register(Type type, ForgeConfigSpec spec) {
		ModContainer container = ModLoadingContext.get().getActiveContainer();
		container.addConfig(new ContourModConfig(type, spec, container));
	}

	@Override
	public ConfigFileTypeHandler getHandler() {
		return UNWATCHED;
	}

	private static final class Unwatched extends ConfigFileTypeHandler {

		@Override
		public Function<ModConfig, CommentedFileConfig> reader(Path folder) {
			return config -> {
				CommentedFileConfig file = CommentedFileConfig
					.builder(folder.resolve(config.getFileName()))
					.sync()
					.preserveInsertionOrder()
					.autosave()
					.onFileNotFound((path, format) ->
						create(config.getFileName(), path, format))
					.writingMode(WritingMode.REPLACE)
					.build();
				try {
					file.load();
				} catch (ParsingException e) {
					throw new IllegalStateException("Can't read the settings in "
						+ file.getNioPath() + ": " + e.getMessage(), e);
				}
				return file;
			};
		}

		/** As Forge does it: the pack's file if there is one, else empty. */
		private static boolean create(String name, Path path,
				ConfigFormat<?> format) throws IOException {
			Files.createDirectories(path.getParent());
			Path fromPack = FMLPaths.GAMEDIR.get()
				.resolve(FMLConfig.defaultConfigPath()).resolve(name);
			if (Files.exists(fromPack)) {
				Files.copy(fromPack, path);
			} else {
				Files.createFile(path);
				format.initEmptyFile(path);
			}
			return true;
		}

		@Override
		public void unload(Path folder, ModConfig config) {
			// Nothing to stop: the file was never watched.
		}
	}
}
