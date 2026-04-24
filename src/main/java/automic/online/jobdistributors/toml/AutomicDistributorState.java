package automic.online.jobdistributors.toml;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Descriptor-level state persisted under the AutoMic TOML namespace.
 */
public class AutomicDistributorState {

	private String descriptorClass = "";
	private boolean bootstrapComplete = false;
	private final LinkedHashMap<String, String> parameters = new LinkedHashMap<String, String>();

	public String getDescriptorClass() {
		return descriptorClass;
	}

	public void setDescriptorClass(String descriptorClass) {
		this.descriptorClass = (descriptorClass == null) ? "" : descriptorClass;
	}

	public boolean isBootstrapComplete() {
		return bootstrapComplete;
	}

	public void setBootstrapComplete(boolean bootstrapComplete) {
		this.bootstrapComplete = bootstrapComplete;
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
		if (!(obj instanceof AutomicDistributorState)) return false;
		AutomicDistributorState other = (AutomicDistributorState) obj;
		return bootstrapComplete == other.bootstrapComplete
				&& Objects.equals(descriptorClass, other.descriptorClass)
				&& Objects.equals(parameters, other.parameters);
	}

	@Override
	public int hashCode() {
		return Objects.hash(descriptorClass, Boolean.valueOf(bootstrapComplete), parameters);
	}

	@Override
	public String toString() {
		return "AutomicDistributorState{"
				+ "descriptorClass='" + descriptorClass + '\''
				+ ", bootstrapComplete=" + bootstrapComplete
				+ ", parameters=" + parameters
				+ '}';
	}
}
