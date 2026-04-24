package automic.online.jobdistributors.toml;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Narrow TOML reader for the ``tool.automic`` subtree only.
 *
 * <p>This is intentionally not a general TOML parser. It only supports the
 * scalar/value patterns written by {@link AutomicTomlWriter} for Phase 1.</p>
 */
public class AutomicTomlReader {

	private static final String TOOL_AUTOMIC = "tool.automic";
	private static final String DISTRIBUTOR = TOOL_AUTOMIC + ".distributor";
	private static final String DISTRIBUTOR_PARAMETERS = DISTRIBUTOR + ".parameters";
	private static final String COMMANDER = TOOL_AUTOMIC + ".microscope_commander";
	private static final String COMMANDER_PARAMETERS = COMMANDER + ".parameters";
	private static final String JOBS = TOOL_AUTOMIC + ".jobs.";

	public AutomicTomlState readState(File file) throws IOException {
		String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
		return readState(text);
	}

	public AutomicTomlState readState(String text) {
		LinkedHashMap<String, LinkedHashMap<String, Object>> tables = parseTables(text);
		AutomicTomlState state = new AutomicTomlState();

		LinkedHashMap<String, Object> rootValues = tables.get(TOOL_AUTOMIC);
		if (rootValues != null) {
			Object schemaVersion = rootValues.get("schema_version");
			if (schemaVersion instanceof Number) {
				state.setSchemaVersion(((Number) schemaVersion).intValue());
			}
		}

		LinkedHashMap<String, Object> distributorValues = tables.get(DISTRIBUTOR);
		if (distributorValues != null) {
			state.getDistributor().setDescriptorClass(asString(distributorValues.get("descriptor_class")));
			state.getDistributor().setBootstrapComplete(asBoolean(distributorValues.get("bootstrap_complete")));
		}
		state.getDistributor().setParameters(asStringMap(tables.get(DISTRIBUTOR_PARAMETERS)));

		LinkedHashMap<String, Object> commanderValues = tables.get(COMMANDER);
		if (commanderValues != null) {
			state.getCommander().setCommanderClass(asString(commanderValues.get("commander_class")));
		}
		state.getCommander().setParameters(asStringMap(tables.get(COMMANDER_PARAMETERS)));

		for (Map.Entry<String, LinkedHashMap<String, Object>> entry : tables.entrySet()) {
			String tableName = entry.getKey();
			if (!tableName.startsWith(JOBS) || tableName.endsWith(".parameters")) {
				continue;
			}

			String stepId = tableName.substring(JOBS.length());
			if (stepId.isEmpty()) {
				continue;
			}

			AutomicJobState jobState = new AutomicJobState();
			jobState.setStepId(stepId);
			LinkedHashMap<String, Object> jobValues = entry.getValue();
			jobState.setJobClass(asString(jobValues.get("job_class")));
			jobState.setFileTag(asString(jobValues.get("file_tag")));
			jobState.setColumnTag(asString(jobValues.get("column_tag")));
			jobState.setVisualize(asBoolean(jobValues.get("visualize")));
			jobState.setExperimentTag(asString(jobValues.get("experiment_tag")));
			jobState.setParameters(asStringMap(tables.get(tableName + ".parameters")));
			state.putJob(stepId, jobState);
		}

		return state;
	}

	private LinkedHashMap<String, LinkedHashMap<String, Object>> parseTables(String text) {
		LinkedHashMap<String, LinkedHashMap<String, Object>> tables = new LinkedHashMap<String, LinkedHashMap<String, Object>>();
		String currentTable = null;
		String[] lines = text.split("\\r?\\n");
		for (String rawLine : lines) {
			String line = stripComment(rawLine).trim();
			if (line.isEmpty()) {
				continue;
			}

			if (line.startsWith("[") && line.endsWith("]")) {
				String tableName = line.substring(1, line.length() - 1).trim();
				if (isAutomicTable(tableName)) {
					currentTable = tableName;
					if (!tables.containsKey(tableName)) {
						tables.put(tableName, new LinkedHashMap<String, Object>());
					}
				} else {
					currentTable = null;
				}
				continue;
			}

			if (currentTable == null) {
				continue;
			}

			int equalsIndex = line.indexOf('=');
			if (equalsIndex < 0) {
				continue;
			}

			String key = line.substring(0, equalsIndex).trim();
			String valueText = line.substring(equalsIndex + 1).trim();
			tables.get(currentTable).put(key, parseValue(valueText));
		}
		return tables;
	}

	private boolean isAutomicTable(String tableName) {
		return TOOL_AUTOMIC.equals(tableName) || tableName.startsWith(TOOL_AUTOMIC + ".");
	}

	private String stripComment(String rawLine) {
		StringBuilder builder = new StringBuilder();
		boolean inString = false;
		for (int index = 0; index < rawLine.length(); index++) {
			char ch = rawLine.charAt(index);
			if (ch == '"' && !isEscaped(rawLine, index)) {
				inString = !inString;
			}
			if (ch == '#' && !inString) {
				break;
			}
			builder.append(ch);
		}
		return builder.toString();
	}

	private boolean isEscaped(String text, int index) {
		int backslashCount = 0;
		for (int cursor = index - 1; cursor >= 0 && text.charAt(cursor) == '\\'; cursor--) {
			backslashCount++;
		}
		return (backslashCount % 2) == 1;
	}

	private Object parseValue(String valueText) {
		if (valueText.startsWith("\"") && valueText.endsWith("\"") && valueText.length() >= 2) {
			return unescapeQuoted(valueText.substring(1, valueText.length() - 1));
		}
		if ("true".equalsIgnoreCase(valueText)) {
			return Boolean.TRUE;
		}
		if ("false".equalsIgnoreCase(valueText)) {
			return Boolean.FALSE;
		}
		try {
			return Integer.valueOf(valueText);
		} catch (NumberFormatException ignored) {
			return valueText;
		}
	}

	private String unescapeQuoted(String text) {
		StringBuilder builder = new StringBuilder();
		boolean escaping = false;
		for (int index = 0; index < text.length(); index++) {
			char ch = text.charAt(index);
			if (escaping) {
				if (ch == '"' || ch == '\\') {
					builder.append(ch);
				} else {
					builder.append('\\').append(ch);
				}
				escaping = false;
				continue;
			}
			if (ch == '\\') {
				escaping = true;
				continue;
			}
			builder.append(ch);
		}
		if (escaping) {
			builder.append('\\');
		}
		return builder.toString();
	}

	private String asString(Object value) {
		return (value == null) ? "" : String.valueOf(value);
	}

	private boolean asBoolean(Object value) {
		if (value instanceof Boolean) {
			return ((Boolean) value).booleanValue();
		}
		if (value == null) {
			return false;
		}
		return Boolean.valueOf(String.valueOf(value)).booleanValue();
	}

	private LinkedHashMap<String, String> asStringMap(LinkedHashMap<String, Object> values) {
		LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
		if (values == null) {
			return result;
		}
		for (Map.Entry<String, Object> entry : values.entrySet()) {
			result.put(entry.getKey(), asString(entry.getValue()));
		}
		return result;
	}
}
