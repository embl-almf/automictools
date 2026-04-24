package automic.online.jobdistributors.toml;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import automic.parameters.ParameterCollection;

/**
 * Validates whether a saved TOML state is complete enough for strict reload.
 */
public abstract class AutomicTomlReloadValidator {

	public static void validateBaseState(
			AutomicTomlState state,
			String expectedDescriptorClass,
			String outputRoot,
			AutomicTomlReloadCheckResult result) {
		if (result == null) {
			throw new IllegalArgumentException("result must not be null");
		}
		if (state == null) {
			result.addIssue("No AutoMic state was found in the selected TOML.");
			return;
		}
		if (isBlank(outputRoot)) {
			result.addIssue("Missing [paths].output_root.");
		}
		if (isBlank(state.getDistributor().getDescriptorClass())) {
			result.addIssue("Missing tool.automic.distributor.descriptor_class.");
		} else if (!isBlank(expectedDescriptorClass) && !expectedDescriptorClass.equals(state.getDistributor().getDescriptorClass())) {
			result.addIssue("The TOML belongs to a different job distributor class.");
		}
		if (!state.getDistributor().isBootstrapComplete()) {
			result.addIssue("tool.automic.distributor.bootstrap_complete is false or missing.");
		}
	}

	public static void validateParameterKeys(
			String ownerLabel,
			ParameterCollection expectedParameters,
			Map<String, String> savedValues,
			Set<String> ignoredKeys,
			AutomicTomlReloadCheckResult result) {
		if (expectedParameters == null || result == null) {
			return;
		}
		Map<String, String> safeSavedValues = (savedValues == null) ? Collections.<String, String>emptyMap() : savedValues;
		Set<String> safeIgnoredKeys = (ignoredKeys == null) ? Collections.<String>emptySet() : ignoredKeys;
		for (String key : expectedParameters.getParametersIndetifiers()) {
			if (safeIgnoredKeys.contains(key)) {
				continue;
			}
			if (!safeSavedValues.containsKey(key)) {
				result.addIssue(ownerLabel + " parameter missing in TOML: " + key);
			}
		}
	}

	public static void validateCommanderState(
			String expectedCommanderClass,
			ParameterCollection expectedParameters,
			AutomicCommanderState commanderState,
			AutomicTomlReloadCheckResult result) {
		if (result == null) {
			return;
		}
		if (commanderState == null) {
			result.addIssue("Missing tool.automic.microscope_commander state.");
			return;
		}
		if (isBlank(commanderState.getCommanderClass())) {
			result.addIssue("Missing tool.automic.microscope_commander.commander_class.");
		} else if (!isBlank(expectedCommanderClass) && !expectedCommanderClass.equals(commanderState.getCommanderClass())) {
			result.addIssue("The saved microscope commander does not match the current distributor configuration.");
		}
		validateParameterKeys(
				"Microscope commander",
				expectedParameters,
				commanderState.getParameters(),
				null,
				result);
	}

	public static void validateJobState(
			String stepId,
			String expectedJobClass,
			ParameterCollection expectedParameters,
			AutomicJobState jobState,
			AutomicTomlReloadCheckResult result) {
		if (result == null) {
			return;
		}
		String safeStepId = isBlank(stepId) ? "<unnamed>" : stepId;
		if (jobState == null) {
			result.addIssue("Missing TOML job state for step '" + safeStepId + "'.");
			return;
		}
		if (isBlank(jobState.getJobClass())) {
			result.addIssue("Missing job_class for step '" + safeStepId + "'.");
		} else if (!isBlank(expectedJobClass) && !expectedJobClass.equals(jobState.getJobClass())) {
			result.addIssue("The saved job class for step '" + safeStepId + "' does not match the current distributor.");
		}
		if (isBlank(jobState.getFileTag())) {
			result.addIssue("Missing file_tag for step '" + safeStepId + "'.");
		}
		if (isBlank(jobState.getColumnTag())) {
			result.addIssue("Missing column_tag for step '" + safeStepId + "'.");
		}
		validateParameterKeys(
				"Job '" + safeStepId + "'",
				expectedParameters,
				jobState.getParameters(),
				null,
				result);
	}

	private static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}
