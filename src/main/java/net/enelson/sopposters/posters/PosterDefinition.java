package net.enelson.sopposters.posters;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PosterDefinition {

	private final String id;
	private final PosterType type;
	private final int width;
	private final int height;
	private final String defaultLanguage;
	private final List<String> languages;
	private final int frameCount;
	private final int frameIntervalTicks;

	public PosterDefinition(String id, PosterType type, int width, int height, String defaultLanguage, List<String> languages, int frameCount, int frameIntervalTicks) {
		this.id = id;
		this.type = type;
		this.width = width;
		this.height = height;
		this.defaultLanguage = defaultLanguage;
		this.languages = new ArrayList<String>(languages);
		this.frameCount = frameCount;
		this.frameIntervalTicks = frameIntervalTicks;
	}

	public String getId() {
		return this.id;
	}

	public PosterType getType() {
		return this.type;
	}

	public int getWidth() {
		return this.width;
	}

	public int getHeight() {
		return this.height;
	}

	public String getDefaultLanguage() {
		return this.defaultLanguage;
	}

	public List<String> getLanguages() {
		return Collections.unmodifiableList(this.languages);
	}

	public int getFrameCount() {
		return this.frameCount;
	}

	public int getFrameIntervalTicks() {
		return this.frameIntervalTicks;
	}
}
