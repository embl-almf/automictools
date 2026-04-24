package automic.online.jobdistributors.toml;

public class AutomicTomlPhase2SelfTest {

	public static void main(String[] args) throws Exception {
		shouldReadSharedOutputRoot();
		shouldKeepSharedTomlAndInsertAutomicState();
		System.out.println("AutomicTomlPhase2SelfTest passed");
	}

	private static void shouldReadSharedOutputRoot() {
		String input = ""
				+ "[experiment]\n"
				+ "name = \"Demo\"\n\n"
				+ "[paths]\n"
				+ "output_root = \"D:/Users/Alice/demo\"\n";

		String outputRoot = AutomicSharedTomlReader.readOutputRoot(input);
		if (!"D:/Users/Alice/demo".equals(outputRoot)) {
			throw new AssertionError("Expected output_root to be read from [paths]");
		}
	}

	private static void shouldKeepSharedTomlAndInsertAutomicState() {
		String sharedToml = ""
				+ "[experiment]\n"
				+ "name = \"Demo\"\n";

		AutomicTomlState state = new AutomicTomlState();
		state.getDistributor().setDescriptorClass("example.Descriptor");
		state.getDistributor().setBootstrapComplete(true);
		state.getDistributor().getParameters().put("Experiment folder", "D:/Users/Alice/demo");

		String withOutputRoot = AutomicSharedTomlWriter.upsertOutputRoot(sharedToml, "D:/Users/Alice/demo");
		String rendered = new AutomicTomlWriter().upsertState(withOutputRoot, state);
		if (rendered.indexOf("[paths]") < 0) {
			throw new AssertionError("Shared TOML content should stay in place");
		}
		if (rendered.indexOf("[tool.automic]") < 0) {
			throw new AssertionError("AutoMic state should be appended");
		}

		String outputRoot = AutomicSharedTomlReader.readOutputRoot(rendered);
		if (!"D:/Users/Alice/demo".equals(outputRoot)) {
			throw new AssertionError("Shared output_root should survive the AutoMic upsert");
		}
	}
}
