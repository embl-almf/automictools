package automic.online.jobdistributors.toml;

import java.util.LinkedHashMap;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;

public class AutomicTomlPhase1SelfTest {

	public static void main(String[] args) {
		testParameterCollectionAdapterRoundtrip();
		testTomlStateRoundtrip();
		testUpsertReplacesExistingToolAutomicSection();
		System.out.println("AutomicTomlPhase1SelfTest passed");
	}

	private static void testParameterCollectionAdapterRoundtrip() {
		ParameterCollection source = new ParameterCollection();
		source.addParameter("Script path", "C:/analysis/run.groovy", null, ParameterType.FILEPATH_PARAMETER);
		source.addParameter("Time delay", Integer.valueOf(5), null, ParameterType.INT_PARAMETER);
		source.addParameter("Invert", Boolean.TRUE, null, ParameterType.BOOL_PARAMETER);

		LinkedHashMap<String, String> rawValues = ParameterCollectionTomlAdapter.toStringMap(source);
		assertEquals("C:/analysis/run.groovy", rawValues.get("Script path"), "Script path should round-trip as string");
		assertEquals("5", rawValues.get("Time delay"), "Integer parameter should serialize to string");
		assertEquals("true", rawValues.get("Invert"), "Boolean parameter should serialize to string");

		ParameterCollection target = new ParameterCollection();
		target.addParameter("Script path", null, null, ParameterType.FILEPATH_PARAMETER);
		target.addParameter("Time delay", null, null, ParameterType.INT_PARAMETER);
		target.addParameter("Invert", null, null, ParameterType.BOOL_PARAMETER);

		ParameterCollectionTomlAdapter.applyStringMap(target, rawValues);
		assertEquals("C:/analysis/run.groovy", target.getParameterValue("Script path"), "Script path should restore");
		assertEquals(Integer.valueOf(5), target.getParameterValue("Time delay"), "Integer should restore");
		assertEquals(Boolean.TRUE, target.getParameterValue("Invert"), "Boolean should restore");
	}

	private static void testTomlStateRoundtrip() {
		AutomicTomlState state = new AutomicTomlState();
		state.getDistributor().setDescriptorClass("example.Descriptor");
		state.getDistributor().setBootstrapComplete(true);
		state.getDistributor().getParameters().put("Experiment folder", "D:/Runs/20260423");
		state.getDistributor().getParameters().put("Analyse changed files", "false");

		state.getCommander().setCommanderClass("example.Commander");
		state.getCommander().getParameters().put("Port", "5555");

		AutomicJobState autofocus = new AutomicJobState();
		autofocus.setJobClass("example.JobAutofocus");
		autofocus.setFileTag("AF--");
		autofocus.setColumnTag("AF");
		autofocus.setVisualize(true);
		autofocus.getParameters().put("Time delay", "3");
		state.putJob("AF", autofocus);

		AutomicJobState lowZoom = new AutomicJobState();
		lowZoom.setJobClass("example.JobLowZoom");
		lowZoom.setFileTag("LowZoom--");
		lowZoom.setColumnTag("LowZoom");
		lowZoom.setVisualize(false);
		lowZoom.setExperimentTag("Overview");
		lowZoom.getParameters().put("Script path", "C:/analysis/lowzoom.groovy");
		state.putJob("LowZoom", lowZoom);

		AutomicTomlWriter writer = new AutomicTomlWriter();
		String rendered = writer.renderState(state);
		AutomicTomlReader reader = new AutomicTomlReader();
		AutomicTomlState reparsed = reader.readState(rendered);

		assertEquals(state, reparsed, "tool.automic state should round-trip through TOML");
	}

	private static void testUpsertReplacesExistingToolAutomicSection() {
		String existingToml =
				"schema_version = 1\n"
				+ "\n"
				+ "[experiment]\n"
				+ "name = \"Demo\"\n"
				+ "\n"
				+ "[tool.automic]\n"
				+ "schema_version = 999\n"
				+ "\n"
				+ "[tool.automic.distributor]\n"
				+ "descriptor_class = \"old.Descriptor\"\n"
				+ "bootstrap_complete = false\n"
				+ "\n"
				+ "[paths]\n"
				+ "output_root = \"D:/Runs\"\n";

		AutomicTomlState state = new AutomicTomlState();
		state.getDistributor().setDescriptorClass("new.Descriptor");
		state.getDistributor().setBootstrapComplete(true);

		AutomicTomlWriter writer = new AutomicTomlWriter();
		String updated = writer.upsertState(existingToml, state);

		assertTrue(updated.contains("[experiment]"), "Non-AutoMic sections must be preserved");
		assertTrue(updated.contains("[paths]"), "Sections after removed tool.automic block must be preserved");
		assertTrue(updated.contains("descriptor_class = \"new.Descriptor\""), "New tool.automic content must be written");
		assertTrue(!updated.contains("descriptor_class = \"old.Descriptor\""), "Old tool.automic content must be removed");
	}

	private static void assertEquals(Object expected, Object actual, String message) {
		if (expected == null ? actual != null : !expected.equals(actual)) {
			throw new AssertionError(message + " | expected=" + expected + ", actual=" + actual);
		}
	}

	private static void assertTrue(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
