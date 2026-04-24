package automic.online.jobdistributors.toml;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One AutoMic job entry persisted under the AutoMic TOML namespace.
 */
public class AutomicJobState {

	private String stepId = "";
	private String jobClass = "";
	private String fileTag = "";
	private String columnTag = "";
	private boolean visualize = false;
	private String experimentTag = "";
	private final LinkedHashMap<String, String> parameters = new LinkedHashMap<String, String>();

	public String getStepId() {
		return stepId;
	}

	public void setStepId(String stepId) {
		this.stepId = (stepId == null) ? "" : stepId;
	}

	public String getJobClass() {
		return jobClass;
	}

	public void setJobClass(String jobClass) {
		this.jobClass = (jobClass == null) ? "" : jobClass;
	}

	public String getFileTag() {
		return fileTag;
	}

	public void setFileTag(String fileTag) {
		this.fileTag = (fileTag == null) ? "" : fileTag;
	}

	public String getColumnTag() {
		return columnTag;
	}

	public void setColumnTag(String columnTag) {
		this.columnTag = (columnTag == null) ? "" : columnTag;
	}

	public boolean isVisualize() {
		return visualize;
	}

	public void setVisualize(boolean visualize) {
		this.visualize = visualize;
	}

	public String getExperimentTag() {
		return experimentTag;
	}

	public void setExperimentTag(String experimentTag) {
		this.experimentTag = (experimentTag == null) ? "" : experimentTag;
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
		if (!(obj instanceof AutomicJobState)) return false;
		AutomicJobState other = (AutomicJobState) obj;
		return visualize == other.visualize
				&& Objects.equals(stepId, other.stepId)
				&& Objects.equals(jobClass, other.jobClass)
				&& Objects.equals(fileTag, other.fileTag)
				&& Objects.equals(columnTag, other.columnTag)
				&& Objects.equals(experimentTag, other.experimentTag)
				&& Objects.equals(parameters, other.parameters);
	}

	@Override
	public int hashCode() {
		return Objects.hash(stepId, jobClass, fileTag, columnTag, Boolean.valueOf(visualize), experimentTag, parameters);
	}

	@Override
	public String toString() {
		return "AutomicJobState{"
				+ "stepId='" + stepId + '\''
				+ ", jobClass='" + jobClass + '\''
				+ ", fileTag='" + fileTag + '\''
				+ ", columnTag='" + columnTag + '\''
				+ ", visualize=" + visualize
				+ ", experimentTag='" + experimentTag + '\''
				+ ", parameters=" + parameters
				+ '}';
	}
}
