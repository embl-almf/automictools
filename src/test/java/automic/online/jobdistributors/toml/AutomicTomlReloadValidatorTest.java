package automic.online.jobdistributors.toml;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;

public class AutomicTomlReloadValidatorTest {

	public static void main(String[] args) {
		shouldAcceptSavedTagsThatDifferFromDistributorDefaults();
		shouldRejectMissingFileTagOrColumnTag();
		System.out.println("AutomicTomlReloadValidatorTest passed");
	}

	private static void shouldAcceptSavedTagsThatDifferFromDistributorDefaults() {
		ParameterCollection jobParameters = new ParameterCollection();
		jobParameters.addParameter("Threshold", "7", "7", ParameterType.STRING_PARAMETER);

		AutomicJobState jobState = new AutomicJobState();
		jobState.setStepId("LowZoomStep");
		jobState.setJobClass("automic.online.jobs.common.Job_RecordFinish");
		jobState.setFileTag("PipelineLowZoom--");
		jobState.setColumnTag("PipelineLowZoom");
		jobState.setVisualize(false);
		jobState.getParameters().put("Threshold", "7");

		AutomicTomlReloadCheckResult result = new AutomicTomlReloadCheckResult();
		AutomicTomlReloadValidator.validateJobState(
				"LowZoomStep",
				"automic.online.jobs.common.Job_RecordFinish",
				jobParameters,
				jobState,
				result);

		assertTrue(result.isComplete(), "Reload validation should accept saved tags that differ from code defaults.");
	}

	private static void shouldRejectMissingFileTagOrColumnTag() {
		ParameterCollection jobParameters = new ParameterCollection();
		jobParameters.addParameter("Threshold", "7", "7", ParameterType.STRING_PARAMETER);

		AutomicJobState jobState = new AutomicJobState();
		jobState.setStepId("LowZoomStep");
		jobState.setJobClass("automic.online.jobs.common.Job_RecordFinish");
		jobState.setFileTag("");
		jobState.setColumnTag("");
		jobState.getParameters().put("Threshold", "7");

		AutomicTomlReloadCheckResult result = new AutomicTomlReloadCheckResult();
		AutomicTomlReloadValidator.validateJobState(
				"LowZoomStep",
				"automic.online.jobs.common.Job_RecordFinish",
				jobParameters,
				jobState,
				result);

		assertTrue(!result.isComplete(), "Reload validation should reject missing tags.");
	}

	private static void assertTrue(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
