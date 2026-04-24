package automic.online.jobdistributors.toml;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Writes the in-memory AutoMic TOML state back into the tool.automic subtree.
 */
public class AutomicTomlWriter {

	private static final String TOOL_AUTOMIC = "tool.automic";

	public void writeState(File file, AutomicTomlState state) throws IOException {
		String existing = file.exists()
				? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)
				: "";
		String updated = upsertState(existing, state);
		Files.write(file.toPath(), updated.getBytes(StandardCharsets.UTF_8));
	}

	public String upsertState(String existingToml, AutomicTomlState state) {
		String base = removeExistingAutomicSection(existingToml);
		StringBuilder builder = new StringBuilder();
		builder.append(base.trim());
		if (builder.length() > 0) {
			builder.append(System.lineSeparator()).append(System.lineSeparator());
		}
		builder.append(renderState(state));
		return builder.toString();
	}

	public String renderState(AutomicTomlState state) {
		StringBuilder builder = new StringBuilder();
		builder.append("[tool.automic]").append(System.lineSeparator());
		builder.append("schema_version = ").append(state.getSchemaVersion()).append(System.lineSeparator());
		builder.append(System.lineSeparator());

		if (!state.getDistributor().getDescriptorClass().isEmpty()
				|| state.getDistributor().isBootstrapComplete()
				|| !state.getDistributor().getParameters().isEmpty()) {
			builder.append("[tool.automic.distributor]").append(System.lineSeparator());
			if (!state.getDistributor().getDescriptorClass().isEmpty()) {
				builder.append("descriptor_class = ").append(formatString(state.getDistributor().getDescriptorClass())).append(System.lineSeparator());
			}
			builder.append("bootstrap_complete = ").append(state.getDistributor().isBootstrapComplete() ? "true" : "false").append(System.lineSeparator());
			builder.append(System.lineSeparator());
			renderStringMap(builder, "tool.automic.distributor.parameters", state.getDistributor().getParameters());
		}

		if (!state.getCommander().getCommanderClass().isEmpty()
				|| !state.getCommander().getParameters().isEmpty()) {
			builder.append("[tool.automic.microscope_commander]").append(System.lineSeparator());
			if (!state.getCommander().getCommanderClass().isEmpty()) {
				builder.append("commander_class = ").append(formatString(state.getCommander().getCommanderClass())).append(System.lineSeparator());
			}
			builder.append(System.lineSeparator());
			renderStringMap(builder, "tool.automic.microscope_commander.parameters", state.getCommander().getParameters());
		}

		for (Map.Entry<String, AutomicJobState> entry : state.getJobs().entrySet()) {
			String stepId = entry.getKey();
			AutomicJobState jobState = entry.getValue();
			builder.append("[tool.automic.jobs.").append(stepId).append("]").append(System.lineSeparator());
			if (!jobState.getJobClass().isEmpty()) {
				builder.append("job_class = ").append(formatString(jobState.getJobClass())).append(System.lineSeparator());
			}
			builder.append("file_tag = ").append(formatString(jobState.getFileTag())).append(System.lineSeparator());
			builder.append("column_tag = ").append(formatString(jobState.getColumnTag())).append(System.lineSeparator());
			builder.append("visualize = ").append(jobState.isVisualize() ? "true" : "false").append(System.lineSeparator());
			if (!jobState.getExperimentTag().isEmpty()) {
				builder.append("experiment_tag = ").append(formatString(jobState.getExperimentTag())).append(System.lineSeparator());
			}
			builder.append(System.lineSeparator());
			renderStringMap(builder, "tool.automic.jobs." + stepId + ".parameters", jobState.getParameters());
		}

		return builder.toString().trim() + System.lineSeparator();
	}

	private void renderStringMap(StringBuilder builder, String tableName, Map<String, String> values) {
		if (values == null || values.isEmpty()) {
			return;
		}
		builder.append("[").append(tableName).append("]").append(System.lineSeparator());
		for (Map.Entry<String, String> entry : values.entrySet()) {
			builder.append(entry.getKey())
					.append(" = ")
					.append(formatString(entry.getValue()))
					.append(System.lineSeparator());
		}
		builder.append(System.lineSeparator());
	}

	private String formatString(String value) {
		String safeValue = (value == null) ? "" : value;
		String escaped = safeValue.replace("\\", "\\\\").replace("\"", "\\\"");
		return "\"" + escaped + "\"";
	}

	private String removeExistingAutomicSection(String existingToml) {
		List<String> keptLines = new ArrayList<String>();
		boolean skippingAutomic = false;
		String[] lines = existingToml.split("\\r?\\n");
		for (String line : lines) {
			String trimmed = line.trim();
			if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
				String tableName = trimmed.substring(1, trimmed.length() - 1).trim();
				if (TOOL_AUTOMIC.equals(tableName) || tableName.startsWith(TOOL_AUTOMIC + ".")) {
					skippingAutomic = true;
					continue;
				}
				skippingAutomic = false;
			}
			if (!skippingAutomic) {
				keptLines.add(line);
			}
		}
		return joinLines(keptLines).trim();
	}

	private String joinLines(List<String> lines) {
		StringBuilder builder = new StringBuilder();
		for (int index = 0; index < lines.size(); index++) {
			builder.append(lines.get(index));
			if (index + 1 < lines.size()) {
				builder.append(System.lineSeparator());
			}
		}
		return builder.toString();
	}
}
