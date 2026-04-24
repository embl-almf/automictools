package automic.online.jobdistributors.toml;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Stores the TOML-backed microscope commander class and parameter values.
 */
public class AutomicCommanderState {

	private String commanderClass = "";
	private final LinkedHashMap<String, String> parameters = new LinkedHashMap<String, String>();

	public String getCommanderClass() {
		return commanderClass;
	}

	public void setCommanderClass(String commanderClass) {
		this.commanderClass = (commanderClass == null) ? "" : commanderClass;
	}

	public LinkedHashMap<String, String> getParameters() {
		return parameters;
	}

	public void setParameters(Map<String, String> values) {
		parameters.clear();
		if (values != null) {
			parameters.putAll(values);
		}
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (!(obj instanceof AutomicCommanderState)) return false;
		AutomicCommanderState other = (AutomicCommanderState) obj;
		return Objects.equals(commanderClass, other.commanderClass)
				&& Objects.equals(parameters, other.parameters);
	}

	@Override
	public int hashCode() {
		return Objects.hash(commanderClass, parameters);
	}
}
