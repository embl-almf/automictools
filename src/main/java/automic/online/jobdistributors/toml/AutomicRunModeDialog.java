package automic.online.jobdistributors.toml;

import java.io.File;

import fiji.util.gui.GenericDialogPlus;
import ij.gui.GenericDialog;

/**
 * Shows the small pre-run dialog for choosing the AutoMic TOML mode.
 */
public final class AutomicRunModeDialog {
	private static final String KEY_MODE = "Run mode";
	private static final String KEY_TOML_PATH = "Experiment TOML";

	private AutomicRunModeDialog() {
	}

	public static AutomicTomlContext showDialog() {
		GenericDialog modeDialog = new GenericDialog("AutoMicTools run mode");
		modeDialog.addChoice(KEY_MODE, AutomicRunMode.labels(), AutomicRunMode.CURRENT.getLabel());
		modeDialog.showDialog();
		if (modeDialog.wasCanceled()) {
			return null;
		}

		AutomicRunMode runMode = AutomicRunMode.fromLabel(modeDialog.getNextChoice());
		if (AutomicRunMode.CURRENT.equals(runMode)) {
			return AutomicTomlContext.currentMode();
		}

		GenericDialogPlus tomlDialog = new GenericDialogPlus("Experiment TOML");
		if (AutomicRunMode.TOML_CREATE.equals(runMode)) {
			tomlDialog.addMessage("Choose an existing TOML to update it, or enter a new TOML path to create one there during setup.");
		}
		else {
			tomlDialog.addMessage("Choose the TOML file to reload for this AutoMicTools run.");
		}
		tomlDialog.addFileField(KEY_TOML_PATH, "", 60);
		tomlDialog.showDialog();
		if (tomlDialog.wasCanceled()) {
			return null;
		}

		String tomlPath = tomlDialog.getNextString().trim();
		File tomlFile = tomlPath.isEmpty() ? null : new File(tomlPath);
		return new AutomicTomlContext(runMode, tomlFile);
	}
}
