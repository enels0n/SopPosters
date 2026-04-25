package net.enelson.sopposters.posters;

import java.util.Locale;

public enum PosterType {

	LOCALIZED,
	STATIC,
	ANIMATED;

	public static PosterType fromString(String value) {
		if (value == null || value.trim().isEmpty()) {
			return LOCALIZED;
		}
		String normalized = value.trim().toUpperCase(Locale.ROOT);
		for (PosterType type : values()) {
			if (type.name().equals(normalized)) {
				return type;
			}
		}
		throw new IllegalArgumentException("Unknown poster type: " + value);
	}

	public String getConfigName() {
		return this.name().toLowerCase(Locale.ROOT);
	}
}
