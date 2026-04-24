package automic.online.jobdistributors.toml;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal writer/updater for shared experiment TOML values outside
 * {@code tool.automic}.
 */
public abstract class AutomicSharedTomlWriter {

	private static final String PATHS_TABLE = "paths";

	public static String upsertOutputRoot(String existingToml, String outputRoot) {
		String[] lines = existingToml.split("\\r?\\n", -1);
		List<String> updatedLines = new ArrayList<String>();
		boolean inPathsTable = false;
		boolean pathsTableSeen = false;
		boolean outputRootWritten = false;

		for (String line : lines) {
			String trimmed = line.trim();
			if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
				if (inPathsTable && !outputRootWritten) {
					updatedLines.add("output_root = " + formatString(outputRoot));
					outputRootWritten = true;
				}
				String tableName = trimmed.substring(1, trimmed.length() - 1).trim();
				inPathsTable = PATHS_TABLE.equals(tableName);
				if (inPathsTable) {
					pathsTableSeen = true;
				}
				updatedLines.add(line);
				continue;
			}

			if (!inPathsTable) {
				updatedLines.add(line);
				continue;
			}

			if (trimmed.startsWith("output_root")) {
				if (!outputRootWritten) {
					updatedLines.add("output_root = " + formatString(outputRoot));
					outputRootWritten = true;
				}
				continue;
			}

			updatedLines.add(line);
		}

		if (pathsTableSeen && !outputRootWritten) {
			updatedLines.add("output_root = " + formatString(outputRoot));
			outputRootWritten = true;
		}

		String rendered = joinLines(updatedLines).trim();
		if (!pathsTableSeen) {
			if (!rendered.isEmpty()) {
				rendered += System.lineSeparator() + System.lineSeparator();
			}
			rendered += "[paths]" + System.lineSeparator();
			rendered += "output_root = " + formatString(outputRoot);
		}

		return rendered.trim() + System.lineSeparator();
	}

	private static String formatString(String value) {
		String safeValue = (value == null) ? "" : value;
		String escaped = safeValue.replace("\\", "\\\\").replace("\"", "\\\"");
		return "\"" + escaped + "\"";
	}

	private static String joinLines(List<String> lines) {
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
