package automic.online.jobdistributors.toml;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import automic.parameters.ParameterCollection;

/**
 * Converts legacy AutoMic parameter collections to and from string maps for
 * TOML-backed persistence.
 */
public abstract class ParameterCollectionTomlAdapter {

	public static LinkedHashMap<String, String> toStringMap(ParameterCollection collection) {
		if (collection == null) {
			throw new IllegalArgumentException("collection must not be null");
		}

		LinkedHashMap<String, String> values = new LinkedHashMap<String, String>();
		Set<String> parameterKeys = collection.getParametersIndetifiers();
		for (String key : parameterKeys) {
			values.put(key, collection.getParameterStringValue(key));
		}
		return values;
	}

	public static void applyStringMap(ParameterCollection collection, Map<String, String> values) {
		applyStringMap(collection, values, false);
	}

	public static void applyStringMap(ParameterCollection collection, Map<String, String> values, boolean ignoreUnknownKeys) {
		if (collection == null) {
			throw new IllegalArgumentException("collection must not be null");
		}
		if (values == null) {
			return;
		}

		for (Map.Entry<String, String> entry : values.entrySet()) {
			String key = entry.getKey();
			if (!collection.hasParameterKey(key)) {
				if (ignoreUnknownKeys) {
					continue;
				}
				throw new IllegalArgumentException("No parameter with key " + key);
			}
			collection.setParameterValueFromString(key, entry.getValue());
		}
	}
}
