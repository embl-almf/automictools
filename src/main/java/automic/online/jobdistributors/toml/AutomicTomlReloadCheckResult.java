package automic.online.jobdistributors.toml;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Collects missing or incompatible pieces found during TOML_reload validation.
 */
public class AutomicTomlReloadCheckResult {

	private final ArrayList<String> issues = new ArrayList<String>();

	public void addIssue(String issue) {
		if (issue == null) {
			return;
		}
		String trimmedIssue = issue.trim();
		if (trimmedIssue.isEmpty()) {
			return;
		}
		if (!issues.contains(trimmedIssue)) {
			issues.add(trimmedIssue);
		}
	}

	public boolean isComplete() {
		return issues.isEmpty();
	}

	public List<String> getIssues() {
		return Collections.unmodifiableList(issues);
	}

	public String formatIssues() {
		StringBuilder builder = new StringBuilder();
		for (String issue : issues) {
			if (builder.length() > 0) {
				builder.append('\n');
			}
			builder.append("- ");
			builder.append(issue);
		}
		return builder.toString();
	}
}
