package automic.online.jobdistributors.toml;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Minimal helper for reading shared experiment TOML values that live outside
 * the AutoMic-specific {@code tool.automic} namespace.
 */
public abstract class AutomicSharedTomlReader {

	private static final String PATHS_TABLE = "paths";
	private static final String OUTPUT_ROOT_KEY = "output_root";

	public static String readOutputRoot(File file) throws IOException {
		String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
		return readOutputRoot(text);
	}

	public static String readOutputRoot(String text) {
		String currentTable = null;
		String[] lines = text.split("\\r?\\n");
		for (String rawLine : lines) {
			String line = stripComment(rawLine).trim();
			if (line.isEmpty()) {
				continue;
			}

			if (line.startsWith("[") && line.endsWith("]")) {
				currentTable = line.substring(1, line.length() - 1).trim();
				continue;
			}

			if (!PATHS_TABLE.equals(currentTable)) {
				continue;
			}

			int equalsIndex = line.indexOf('=');
			if (equalsIndex < 0) {
				continue;
			}

			String key = line.substring(0, equalsIndex).trim();
			if (!OUTPUT_ROOT_KEY.equals(key)) {
				continue;
			}

			String valueText = line.substring(equalsIndex + 1).trim();
			return parseQuotedOrRawValue(valueText);
		}
		return "";
	}

	private static String stripComment(String rawLine) {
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

	private static boolean isEscaped(String text, int index) {
		int backslashCount = 0;
		for (int cursor = index - 1; cursor >= 0 && text.charAt(cursor) == '\\'; cursor--) {
			backslashCount++;
		}
		return (backslashCount % 2) == 1;
	}

	private static String parseQuotedOrRawValue(String valueText) {
		if (valueText.startsWith("\"") && valueText.endsWith("\"") && valueText.length() >= 2) {
			return unescapeQuoted(valueText.substring(1, valueText.length() - 1));
		}
		return valueText;
	}

	private static String unescapeQuoted(String text) {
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
}
