package automic.online.jobdistributors.toml;

import automic.parameters.ParameterCollection;

/**
 * Small helpers for capturing legacy AutoMic runtime state into the Phase 1
 * TOML state model.
 */
public abstract class AutomicTomlStateBuilder {

	public static AutomicDistributorState distributorState(
			String descriptorClass,
			boolean bootstrapComplete,
			ParameterCollection parameters) {
		AutomicDistributorState state = new AutomicDistributorState();
		state.setDescriptorClass(descriptorClass);
		state.setBootstrapComplete(bootstrapComplete);
		state.setParameters(ParameterCollectionTomlAdapter.toStringMap(parameters));
		return state;
	}

	public static AutomicCommanderState commanderState(
			String commanderClass,
			ParameterCollection parameters) {
		AutomicCommanderState state = new AutomicCommanderState();
		state.setCommanderClass(commanderClass);
		state.setParameters(ParameterCollectionTomlAdapter.toStringMap(parameters));
		return state;
	}

	public static AutomicJobState jobState(
			String stepId,
			String jobClass,
			String fileTag,
			String columnTag,
			boolean visualize,
			String experimentTag,
			ParameterCollection parameters) {
		AutomicJobState state = new AutomicJobState();
		state.setStepId(stepId);
		state.setJobClass(jobClass);
		state.setFileTag(fileTag);
		state.setColumnTag(columnTag);
		state.setVisualize(visualize);
		state.setExperimentTag(experimentTag);
		state.setParameters(ParameterCollectionTomlAdapter.toStringMap(parameters));
		return state;
	}
}
