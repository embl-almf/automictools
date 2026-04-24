package automic.online.jobdistributors.toml;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;

public class AutomicTomlTagRoundTripTest {

	public static void main(String[] args) {
		ParameterCollection jobParameters = new ParameterCollection();
		jobParameters.addParameter("Maximum displacement (pixels)", "300", "300", ParameterType.STRING_PARAMETER);

		AutomicTomlState state = new AutomicTomlState();
		state.putJob(
				"LowZoomStep",
				AutomicTomlStateBuilder.jobState(
						"LowZoomStep",
						"automic.online.jobs.common.Job_RecordFinish",
						"PipelineLowZoom--",
						"PipelineLowZoom",
						true,
						"",
						jobParameters));

		String renderedToml = new AutomicTomlWriter().renderState(state);
		AutomicTomlState reloadedState = new AutomicTomlReader().readState(renderedToml);

		assertTrue(reloadedState.getJobs().containsKey("LowZoomStep"), "Stable step id should be preserved.");
		assertEquals("PipelineLowZoom--", reloadedState.getJobs().get("LowZoomStep").getFileTag(), "file_tag should round-trip.");
		assertEquals("PipelineLowZoom", reloadedState.getJobs().get("LowZoomStep").getColumnTag(), "column_tag should round-trip.");
		System.out.println("AutomicTomlTagRoundTripTest passed");
	}

	private static void assertTrue(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static void assertEquals(String expected, String actual, String message) {
		if (expected == null ? actual != null : !expected.equals(actual)) {
			throw new AssertionError(message + " Expected: " + expected + " but was: " + actual);
		}
	}
}
