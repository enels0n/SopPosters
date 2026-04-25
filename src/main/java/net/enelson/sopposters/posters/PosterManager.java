package net.enelson.sopposters.posters;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;

import org.bukkit.configuration.file.YamlConfiguration;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import net.enelson.sopposters.SopPosters;
import net.enelson.sopposters.maps.LangMap;

public class PosterManager {

	private final SopPosters plugin;
	private final File sourceFolder;
	private final File mapsFolder;
	private final File postersFolder;

	public PosterManager(SopPosters plugin) {
		this.plugin = plugin;
		this.sourceFolder = new File(plugin.getDataFolder(), "source-images");
		this.mapsFolder = new File(plugin.getDataFolder(), "maps");
		this.postersFolder = new File(plugin.getDataFolder(), "posters");
		this.sourceFolder.mkdirs();
		this.mapsFolder.mkdirs();
		this.postersFolder.mkdirs();
	}

	public PosterDefinition cutPoster(String posterId) throws IOException {
		return this.cutPoster(PosterType.LOCALIZED, posterId, 10);
	}

	public PosterDefinition cutPoster(PosterType type, String posterId, int frameIntervalTicks) throws IOException {
		switch (type) {
			case STATIC:
				return this.cutStaticPoster(posterId);
			case ANIMATED:
				return this.cutAnimatedPoster(posterId, frameIntervalTicks);
			case LOCALIZED:
			default:
				return this.cutLocalizedPoster(posterId);
		}
	}

	private PosterDefinition cutLocalizedPoster(String posterId) throws IOException {
		String defaultLanguage = this.plugin.getConfigManager().getConfigs().getString("default-language", "en").toLowerCase(Locale.ROOT);
		Map<String, File> sourceImages = this.findSourceImages(posterId);
		if (!sourceImages.containsKey(defaultLanguage)) {
			throw new IOException("Missing fallback image: " + posterId + "-" + defaultLanguage + ".png");
		}

		BufferedImage fallbackImage = ImageIO.read(sourceImages.get(defaultLanguage));
		if (fallbackImage == null) {
			throw new IOException("Unable to read fallback image for " + posterId);
		}

		int width = fallbackImage.getWidth();
		int height = fallbackImage.getHeight();
		this.validateDimensions(width, height, posterId);

		int widthMaps = width / 128;
		int heightMaps = height / 128;

		File posterMapsFolder = new File(this.mapsFolder, posterId);
		if (!posterMapsFolder.exists()) {
			posterMapsFolder.mkdirs();
		}

		List<String> languages = new ArrayList<String>();
		for (Map.Entry<String, File> entry : sourceImages.entrySet()) {
			String language = entry.getKey();
			BufferedImage image = ImageIO.read(entry.getValue());
			if (image == null) {
				throw new IOException("Unable to read image " + entry.getValue().getName());
			}
			if (image.getWidth() != width || image.getHeight() != height) {
				throw new IOException("Image " + entry.getValue().getName() + " has different size from fallback.");
			}

			File languageFolder = new File(posterMapsFolder, language);
			if (!languageFolder.exists()) {
				languageFolder.mkdirs();
			}

			int index = 1;
			for (int row = 0; row < heightMaps; row++) {
				for (int column = 0; column < widthMaps; column++) {
					BufferedImage tile = image.getSubimage(column * 128, row * 128, 128, 128);
					File output = new File(languageFolder, index + ".png");
					ImageIO.write(tile, "png", output);
					LangMap.precomputeCache(output);
					index++;
				}
			}

			languages.add(language);
		}

		PosterDefinition definition = new PosterDefinition(posterId, PosterType.LOCALIZED, widthMaps, heightMaps, defaultLanguage, languages, 1, 10);
		this.saveDefinition(definition);
		return definition;
	}

	private PosterDefinition cutStaticPoster(String posterId) throws IOException {
		File source = new File(this.sourceFolder, posterId + ".png");
		if (!source.exists()) {
			throw new IOException("Missing source image: " + source.getName());
		}

		BufferedImage image = ImageIO.read(source);
		if (image == null) {
			throw new IOException("Unable to read image for " + posterId);
		}

		int width = image.getWidth();
		int height = image.getHeight();
		this.validateDimensions(width, height, posterId);

		int widthMaps = width / 128;
		int heightMaps = height / 128;
		File typeFolder = new File(new File(this.mapsFolder, posterId), "static");
		typeFolder.mkdirs();

		int index = 1;
		for (int row = 0; row < heightMaps; row++) {
			for (int column = 0; column < widthMaps; column++) {
				BufferedImage tile = image.getSubimage(column * 128, row * 128, 128, 128);
				File output = new File(typeFolder, index + ".png");
				ImageIO.write(tile, "png", output);
				LangMap.precomputeCache(output);
				index++;
			}
		}

		PosterDefinition definition = new PosterDefinition(posterId, PosterType.STATIC, widthMaps, heightMaps, "static", Collections.<String>emptyList(), 1, 10);
		this.saveDefinition(definition);
		return definition;
	}

	private PosterDefinition cutAnimatedPoster(String posterId, int frameIntervalTicks) throws IOException {
		List<BufferedImage> frames = this.loadAnimatedFrames(posterId);
		if (frames.isEmpty()) {
			throw new IOException("Missing animated source images. Use " + posterId + ".gif or " + posterId + "-frame1.png, " + posterId + "-frame2.png, ...");
		}

		BufferedImage first = frames.get(0);
		int width = first.getWidth();
		int height = first.getHeight();
		this.validateDimensions(width, height, posterId);
		int widthMaps = width / 128;
		int heightMaps = height / 128;

		File posterFolder = new File(new File(this.mapsFolder, posterId), "frames");
		posterFolder.mkdirs();

		int frameNumber = 1;
		for (BufferedImage image : frames) {
			if (image.getWidth() != width || image.getHeight() != height) {
				throw new IOException("Animated source frame " + frameNumber + " has different size from the first frame.");
			}

			File frameFolder = new File(posterFolder, String.valueOf(frameNumber));
			frameFolder.mkdirs();
			int tileIndex = 1;
			for (int row = 0; row < heightMaps; row++) {
				for (int column = 0; column < widthMaps; column++) {
					BufferedImage tile = image.getSubimage(column * 128, row * 128, 128, 128);
					File output = new File(frameFolder, tileIndex + ".png");
					ImageIO.write(tile, "png", output);
					LangMap.precomputeCache(output);
					tileIndex++;
				}
			}
			frameNumber++;
		}

		PosterDefinition definition = new PosterDefinition(
			posterId,
			PosterType.ANIMATED,
			widthMaps,
			heightMaps,
			"animated",
			Collections.<String>emptyList(),
			frames.size(),
			Math.max(1, frameIntervalTicks)
		);
		this.saveDefinition(definition);
		return definition;
	}

	public PosterDefinition loadPoster(String posterId) {
		File file = this.getPosterFile(posterId);
		if (!file.exists()) {
			return null;
		}

		YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
		List<String> languages = yaml.getStringList("languages");
		return new PosterDefinition(
			yaml.getString("id", posterId),
			PosterType.fromString(yaml.getString("type", "localized")),
			yaml.getInt("width"),
			yaml.getInt("height"),
			yaml.getString("default-language", "en").toLowerCase(Locale.ROOT),
			languages,
			Math.max(1, yaml.getInt("frame-count", 1)),
			Math.max(1, yaml.getInt("frame-interval-ticks", 10))
		);
	}

	public String getTilePath(String posterId, String language, int index) {
		return "maps/" + posterId + "/" + language + "/" + index;
	}

	public String getStaticTilePath(String posterId, int index) {
		return "maps/" + posterId + "/static/" + index;
	}

	public List<String> getAnimatedTilePaths(String posterId, int frameCount, int index) {
		List<String> paths = new ArrayList<String>();
		for (int frame = 1; frame <= frameCount; frame++) {
			paths.add("maps/" + posterId + "/frames/" + frame + "/" + index);
		}
		return paths;
	}

	public List<String> getPosterIds() {
		Set<String> posterIds = new LinkedHashSet<String>();
		File[] files = this.postersFolder.listFiles();
		if (files != null) {
			for (File file : files) {
				String name = file.getName();
				if (name.toLowerCase(Locale.ROOT).endsWith(".yml")) {
					posterIds.add(name.substring(0, name.length() - 4));
				}
			}
		}
		return new ArrayList<String>(posterIds);
	}

	public void warmupPosterCaches(PosterDefinition definition) throws IOException {
		switch (definition.getType()) {
			case STATIC:
				this.warmupStaticCaches(definition);
				return;
			case ANIMATED:
				this.warmupAnimatedCaches(definition);
				return;
			case LOCALIZED:
			default:
				for (String language : definition.getLanguages()) {
					for (int index = 1; index <= definition.getWidth() * definition.getHeight(); index++) {
						File file = this.resolveLocalizedTileFile(definition.getId(), language, index);
						this.precomputeCache(file);
					}
				}
		}
	}

	private void warmupStaticCaches(PosterDefinition definition) throws IOException {
		for (int index = 1; index <= definition.getWidth() * definition.getHeight(); index++) {
			this.precomputeCache(this.resolveStaticTileFile(definition.getId(), index));
		}
	}

	private void warmupAnimatedCaches(PosterDefinition definition) throws IOException {
		for (int frame = 1; frame <= definition.getFrameCount(); frame++) {
			for (int index = 1; index <= definition.getWidth() * definition.getHeight(); index++) {
				this.precomputeCache(this.resolveAnimatedTileFile(definition.getId(), frame, index));
			}
		}
	}

	private void precomputeCache(File file) throws IOException {
		if (!file.exists()) {
			throw new IOException("Missing tile image: " + file.getAbsolutePath());
		}
		try {
			LangMap.precomputeCache(file);
		} catch (Exception exception) {
			throw new IOException("Failed to precompute map cache for " + file.getName(), exception);
		}
	}

	private Map<String, File> findSourceImages(String posterId) {
		Map<String, File> sourceImages = new LinkedHashMap<String, File>();
		File[] files = this.sourceFolder.listFiles();
		if (files == null) {
			return sourceImages;
		}

		String prefix = posterId + "-";
		for (File file : files) {
			String name = file.getName();
			if (!name.toLowerCase(Locale.ROOT).endsWith(".png") || !name.startsWith(prefix)) {
				continue;
			}

			String baseName = name.substring(0, name.length() - 4);
			int splitIndex = baseName.lastIndexOf('-');
			if (splitIndex <= 0 || splitIndex == baseName.length() - 1) {
				continue;
			}

			String language = baseName.substring(splitIndex + 1).toLowerCase(Locale.ROOT);
			sourceImages.put(language, file);
		}

		return sourceImages;
	}

	private List<BufferedImage> loadAnimatedFrames(String posterId) throws IOException {
		File gifFile = new File(this.sourceFolder, posterId + ".gif");
		if (gifFile.exists()) {
			return this.extractGifFrames(gifFile);
		}

		List<File> frameFiles = this.findAnimatedSourceImages(posterId);
		List<BufferedImage> frames = new ArrayList<BufferedImage>();
		for (File frameFile : frameFiles) {
			BufferedImage image = ImageIO.read(frameFile);
			if (image == null) {
				throw new IOException("Unable to read frame " + frameFile.getName());
			}
			frames.add(image);
		}
		return frames;
	}

	private List<File> findAnimatedSourceImages(String posterId) {
		List<File> frames = new ArrayList<File>();
		File[] files = this.sourceFolder.listFiles();
		if (files == null) {
			return frames;
		}

		String prefix = posterId + "-";
		for (File file : files) {
			String name = file.getName().toLowerCase(Locale.ROOT);
			if (!name.endsWith(".png")) {
				continue;
			}
			String baseName = name.substring(0, name.length() - 4);
			if (baseName.matches((posterId + "-frame\\d+").toLowerCase(Locale.ROOT)) || baseName.matches((posterId + "-\\d+").toLowerCase(Locale.ROOT))) {
				frames.add(file);
			}
		}

		frames.sort(new Comparator<File>() {
			@Override
			public int compare(File first, File second) {
				return Integer.compare(extractFrameNumber(first.getName()), extractFrameNumber(second.getName()));
			}
		});
		return frames;
	}

	private int extractFrameNumber(String name) {
		String baseName = name.substring(0, name.length() - 4).toLowerCase(Locale.ROOT);
		int dash = baseName.lastIndexOf('-');
		if (dash < 0) {
			return Integer.MAX_VALUE;
		}
		String suffix = baseName.substring(dash + 1).replace("frame", "");
		try {
			return Integer.parseInt(suffix);
		} catch (NumberFormatException ignored) {
			return Integer.MAX_VALUE;
		}
	}

	private List<BufferedImage> extractGifFrames(File gifFile) throws IOException {
		List<BufferedImage> frames = new ArrayList<BufferedImage>();
		try (ImageInputStream stream = ImageIO.createImageInputStream(gifFile)) {
			if (stream == null) {
				throw new IOException("Unable to open gif file " + gifFile.getName());
			}

			Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
			if (!readers.hasNext()) {
				throw new IOException("No GIF reader available for " + gifFile.getName());
			}

			ImageReader reader = readers.next();
			try {
				reader.setInput(stream, false, false);
				int frameCount = reader.getNumImages(true);
				if (frameCount <= 0) {
					return frames;
				}

				BufferedImage firstFrame = reader.read(0);
				int canvasWidth = firstFrame.getWidth();
				int canvasHeight = firstFrame.getHeight();
				BufferedImage canvas = new BufferedImage(canvasWidth, canvasHeight, BufferedImage.TYPE_INT_ARGB);

				for (int index = 0; index < frameCount; index++) {
					BufferedImage rawFrame = reader.read(index);
					IIOMetadata metadata = reader.getImageMetadata(index);
					GifFrameMetadata frameMetadata = this.readGifFrameMetadata(metadata, rawFrame);

					BufferedImage previousCanvas = null;
					if ("restoreToPrevious".equals(frameMetadata.disposalMethod)) {
						previousCanvas = this.copyBufferedImage(canvas);
					}

					Graphics2D drawGraphics = canvas.createGraphics();
					try {
						drawGraphics.drawImage(rawFrame, frameMetadata.left, frameMetadata.top, null);
					} finally {
						drawGraphics.dispose();
					}

					frames.add(this.copyBufferedImage(canvas));

					if ("restoreToBackgroundColor".equals(frameMetadata.disposalMethod)) {
						Graphics2D clearGraphics = canvas.createGraphics();
						try {
							clearGraphics.setComposite(AlphaComposite.Clear);
							clearGraphics.fillRect(frameMetadata.left, frameMetadata.top, frameMetadata.width, frameMetadata.height);
						} finally {
							clearGraphics.dispose();
						}
					} else if ("restoreToPrevious".equals(frameMetadata.disposalMethod) && previousCanvas != null) {
						canvas = previousCanvas;
					}
				}
			} finally {
				reader.dispose();
			}
		}
		return frames;
	}

	private GifFrameMetadata readGifFrameMetadata(IIOMetadata metadata, BufferedImage frame) {
		int left = 0;
		int top = 0;
		int width = frame.getWidth();
		int height = frame.getHeight();
		String disposalMethod = "none";
		if (metadata == null) {
			return new GifFrameMetadata(left, top, width, height, disposalMethod);
		}

		Node root = metadata.getAsTree("javax_imageio_gif_image_1.0");
		Node descriptor = this.findChildNode(root, "ImageDescriptor");
		if (descriptor != null) {
			left = this.parseIntAttribute(descriptor, "imageLeftPosition", left);
			top = this.parseIntAttribute(descriptor, "imageTopPosition", top);
			width = this.parseIntAttribute(descriptor, "imageWidth", width);
			height = this.parseIntAttribute(descriptor, "imageHeight", height);
		}

		Node graphicControl = this.findChildNode(root, "GraphicControlExtension");
		if (graphicControl != null) {
			Node disposalNode = graphicControl.getAttributes() == null ? null : graphicControl.getAttributes().getNamedItem("disposalMethod");
			if (disposalNode != null && disposalNode.getNodeValue() != null && !disposalNode.getNodeValue().isEmpty()) {
				disposalMethod = disposalNode.getNodeValue();
			}
		}

		return new GifFrameMetadata(left, top, width, height, disposalMethod);
	}

	private Node findChildNode(Node parent, String name) {
		if (parent == null) {
			return null;
		}
		NodeList children = parent.getChildNodes();
		for (int index = 0; index < children.getLength(); index++) {
			Node child = children.item(index);
			if (name.equals(child.getNodeName())) {
				return child;
			}
		}
		return null;
	}

	private int parseIntAttribute(Node node, String attributeName, int fallback) {
		if (node == null || node.getAttributes() == null || node.getAttributes().getNamedItem(attributeName) == null) {
			return fallback;
		}
		try {
			return Integer.parseInt(node.getAttributes().getNamedItem(attributeName).getNodeValue());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	private BufferedImage copyBufferedImage(BufferedImage source) {
		BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = copy.createGraphics();
		try {
			graphics.drawImage(source, 0, 0, null);
		} finally {
			graphics.dispose();
		}
		return copy;
	}

	private void validateDimensions(int width, int height, String posterId) throws IOException {
		if (width <= 0 || height <= 0 || width % 128 != 0 || height % 128 != 0) {
			throw new IOException("Poster " + posterId + " must be a multiple of 128x128.");
		}
	}

	private void saveDefinition(PosterDefinition definition) throws IOException {
		YamlConfiguration yaml = new YamlConfiguration();
		yaml.set("id", definition.getId());
		yaml.set("type", definition.getType().getConfigName());
		yaml.set("width", definition.getWidth());
		yaml.set("height", definition.getHeight());
		yaml.set("default-language", definition.getDefaultLanguage());
		yaml.set("languages", definition.getLanguages());
		yaml.set("frame-count", definition.getFrameCount());
		yaml.set("frame-interval-ticks", definition.getFrameIntervalTicks());
		yaml.save(this.getPosterFile(definition.getId()));
	}

	private File getPosterFile(String posterId) {
		return new File(this.postersFolder, posterId + ".yml");
	}

	private File resolveLocalizedTileFile(String posterId, String language, int index) {
		return new File(new File(new File(this.mapsFolder, posterId), language), index + ".png");
	}

	private File resolveStaticTileFile(String posterId, int index) {
		return new File(new File(new File(this.mapsFolder, posterId), "static"), index + ".png");
	}

	private File resolveAnimatedTileFile(String posterId, int frame, int index) {
		return new File(new File(new File(new File(this.mapsFolder, posterId), "frames"), String.valueOf(frame)), index + ".png");
	}

	private static final class GifFrameMetadata {
		private final int left;
		private final int top;
		private final int width;
		private final int height;
		private final String disposalMethod;

		private GifFrameMetadata(int left, int top, int width, int height, String disposalMethod) {
			this.left = left;
			this.top = top;
			this.width = width;
			this.height = height;
			this.disposalMethod = disposalMethod;
		}
	}
}
