package automic.online.jobdistributors.toml;

import java.io.File;

/**
 * Bundles the selected TOML run mode with the optional TOML file path.
 */
public class AutomicTomlContext {
	private final AutomicRunMode runMode;
	private final File tomlFile;

	public AutomicTomlContext(AutomicRunMode runMode, File tomlFile) {
		this.runMode = runMode;
		this.tomlFile = tomlFile;
	}

	public static AutomicTomlContext currentMode() {
		return new AutomicTomlContext(AutomicRunMode.CURRENT, null);
	}

	public AutomicRunMode getRunMode() {
		return runMode;
	}

	public File getTomlFile() {
		return tomlFile;
	}

	public boolean hasTomlFile() {
		return tomlFile != null;
	}
}
