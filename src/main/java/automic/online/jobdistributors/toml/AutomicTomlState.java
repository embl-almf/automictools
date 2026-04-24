package automic.online.jobdistributors.toml;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Root in-memory representation of the tool.automic TOML configuration.
 */
public class AutomicTomlState {

	public static final int CURRENT_SCHEMA_VERSION = 1;

	private int schemaVersion = CURRENT_SCHEMA_VERSION;
	private final AutomicDistributorState distributor = new AutomicDistributorState();
	private final AutomicCommanderState commander = new AutomicCommanderState();
	private final LinkedHashMap<String, AutomicJobState> jobs = new LinkedHashMap<String, AutomicJobState>();

	public int getSchemaVersion() {
		return schemaVersion;
	}

	public void setSchemaVersion(int schemaVersion) {
		this.schemaVersion = schemaVersion;
	}

	public AutomicDistributorState getDistributor() {
		return distributor;
	}

	public AutomicCommanderState getCommander() {
		return commander;
	}

	public LinkedHashMap<String, AutomicJobState> getJobs() {
		return jobs;
	}

	public void setJobs(Map<String, AutomicJobState> jobStates) {
		jobs.clear();
		if (jobStates != null) {
			jobs.putAll(jobStates);
		}
	}

	public void putJob(String stepId, AutomicJobState state) {
		if (stepId == null || state == null) {
			throw new IllegalArgumentException("stepId and state must not be null");
		}
		state.setStepId(stepId);
		jobs.put(stepId, state);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (!(obj instanceof AutomicTomlState)) return false;
		AutomicTomlState other = (AutomicTomlState) obj;
		return schemaVersion == other.schemaVersion
				&& Objects.equals(distributor, other.distributor)
				&& Objects.equals(commander, other.commander)
				&& Objects.equals(jobs, other.jobs);
	}

	@Override
	public int hashCode() {
		return Objects.hash(Integer.valueOf(schemaVersion), distributor, commander, jobs);
	}
}
