package net.createcontour.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ConfigFileTypeHandler;
import net.minecraftforge.fml.config.ConfigTracker;
import org.slf4j.Logger;

/**
 * Takes in edits of one settings file while the game runs, in place of
 * Forge 1.20.1's own file watcher. That one skips an edit when two writes
 * come close together (about 1 in 5 of ours) and doesn't notice editors
 * that replace the file. It also empties and refills the settings on its
 * own thread, so a command that saves in the same moment could write half
 * of them, and a file that an editor has only emptied so far would be
 * filled with defaults. This one looks at the file's time once a second, on the thread
 * that uses the settings. {@link ContourModConfig} keeps Forge's away.
 */
public final class ConfigFile {

	private static final Logger LOGGER = LogUtils.getLogger();

	private final String name;
	private final ForgeConfigSpec spec;
	private final Runnable changed;
	private CommentedFileConfig watched;
	private long seen;
	private long pending;

	/** @param changed runs after an edit was taken in */
	public ConfigFile(String name, ForgeConfigSpec spec, Runnable changed) {
		this.name = name;
		this.spec = spec;
		this.changed = changed;
	}

	/** The open file; null while the settings aren't in one. */
	public CommentedFileConfig open() {
		var config = ConfigTracker.INSTANCE.fileMap().get(name);
		return spec.isLoaded() && config != null
			&& config.getConfigData() instanceof CommentedFileConfig file
			? file : null;
	}

	/** Once a second. */
	public void check() {
		CommentedFileConfig file = open();
		if (file == null)
			return;
		if (file != watched) {
			takeOver(file);
			return;
		}
		long time = time(file);
		// Unchanged for a second: whoever wrote it is done.
		if (time != seen && time == pending)
			reload(file);
		pending = time;
	}

	private void takeOver(CommentedFileConfig file) {
		watched = file;
		seen = pending = time(file);
	}

	/** Takes in an edit from this moment, so a command can't undo it. */
	void refresh() {
		CommentedFileConfig file = open();
		if (file != null && file == watched && time(file) != seen)
			reload(file);
	}

	/** After a write of our own: that isn't an edit. */
	void saved() {
		CommentedFileConfig file = open();
		if (file != null)
			seen = time(file);
	}

	/**
	 * Forge saves its copy of the settings over the file when a world
	 * closes. Takes in an edit from the last moments first, or that would
	 * be undone. A file that can't be read is replaced, but kept beside it.
	 */
	void closing() {
		CommentedFileConfig file = open();
		if (file == null || time(file) == 0)
			return;
		try {
			if (!parse(file).isEmpty())
				file.load();
		} catch (RuntimeException e) {
			ConfigFileTypeHandler.backUpConfig(file);
			LOGGER.warn("[contour] {} can't be read, so the settings in use "
				+ "were saved. The file as it was is kept beside it, ending in "
				+ "-1.toml.bak: {}", name, e.getMessage());
		}
	}

	private static CommentedConfig parse(CommentedFileConfig file) {
		return TomlFormat.instance().createParser()
			.parse(file.getNioPath(), FileNotFoundAction.THROW_ERROR);
	}

	/** When the file was last written; 0 while there is none. */
	private static long time(CommentedFileConfig file) {
		return file.getFile().lastModified();
	}

	private void reload(CommentedFileConfig file) {
		long time = time(file);
		if (time == 0)
			return; // being replaced right now
		seen = time;
		try {
			var edited = parse(file);
			if (edited.isEmpty())
				return; // emptied by an editor that isn't done yet
			if (!spec.isCorrect(edited))
				ConfigFileTypeHandler.backUpConfig(file);
			file.load();
			spec.setConfig(file); // repairs bad values
		} catch (RuntimeException e) {
			LOGGER.warn("[contour] {} can't be read, the settings stay as they "
				+ "were: {}", name, e.getMessage());
			return;
		}
		saved();
		changed.run();
	}
}
