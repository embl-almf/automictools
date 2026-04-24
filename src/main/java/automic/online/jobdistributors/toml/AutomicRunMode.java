package automic.online.jobdistributors.toml;

/**
 * High-level entry modes for the TOML-aware AutoMic startup flow.
 */
public enum AutomicRunMode {
	CURRENT("Current / unchanged"),
	TOML_CREATE("TOML_create"),
	TOML_RELOAD("TOML_reload");

	private final String label;

	AutomicRunMode(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	public static String[] labels() {
		AutomicRunMode[] values = values();
		String[] labels = new String[values.length];
		for (int i = 0; i < values.length; i++) {
			labels[i] = values[i].getLabel();
		}
		return labels;
	}

	public static AutomicRunMode fromLabel(String label) {
		for (AutomicRunMode mode : values()) {
			if (mode.getLabel().equals(label)) {
				return mode;
			}
		}
		return CURRENT;
	}
}
