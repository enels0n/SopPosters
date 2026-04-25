package net.enelson.sopposters.maps;

import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import net.enelson.sopposters.SopPosters;

public class LangMap {

	private static final int CACHE_VERSION = 3;

	private final String language;
	private final int mapId;
	private final int rotation;
	private final List<String> mapFileNames;
	private final int frameIntervalTicks;
	private List<byte[]> frames;

	LangMap(String language, int mapId, String mapFileName, int rotation) {
		this(language, mapId, asList(mapFileName), rotation, 1);
	}

	private LangMap(String language, int mapId, List<String> mapFileNames, int rotation, int frameIntervalTicks) {
		this.language = language;
		this.mapId = mapId;
		this.rotation = rotation;
		this.mapFileNames = new ArrayList<String>(mapFileNames);
		this.frameIntervalTicks = Math.max(1, frameIntervalTicks);
		this.loadMapImage();
	}

	public static LangMap animated(String language, int mapId, List<String> mapFileNames, int rotation, int frameIntervalTicks) {
		return new LangMap(language, mapId, mapFileNames, rotation, frameIntervalTicks);
	}

	public static void precomputeCache(File imageFile) throws IOException {
		try {
			loadOrGenerateBaseColors(imageFile);
		} catch (IOException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new IOException("Unable to precompute cache for " + imageFile.getName(), exception);
		}
	}

	private void loadMapImage() {
		try {
			this.frames = new ArrayList<byte[]>(this.mapFileNames.size());
			for (String mapFileName : this.mapFileNames) {
				File file = resolveImageFile(mapFileName);
				if (!file.exists()) {
					if (SopPosters.getInstance().isPacketDebugEnabled()) {
						SopPosters.getInstance().getLogger().warning("[debug] map image not found: " + file.getAbsolutePath());
					}
					this.frames.add(new byte[128 * 128]);
					continue;
				}

				byte[] baseColors = loadOrGenerateBaseColors(file);
				byte[] rotated = rotateColors(baseColors, this.rotation);
				this.frames.add(rotated);
				if (SopPosters.getInstance().isPacketDebugEnabled()) {
					int nonZero = 0;
					for (byte color : rotated) {
						if (color != 0) {
							nonZero++;
						}
					}
					SopPosters.getInstance().getLogger().info("[debug] loaded map image " + file.getAbsolutePath() + " nonZeroColors=" + nonZero);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			this.frames = new ArrayList<byte[]>(1);
			this.frames.add(new byte[128 * 128]);
		}
	}

	private static List<String> asList(String mapFileName) {
		List<String> fileNames = new ArrayList<String>(1);
		fileNames.add(mapFileName);
		return fileNames;
	}

	private static File resolveImageFile(String mapFileName) {
		File dataFolder = SopPosters.getInstance().getDataFolder();
		if (mapFileName.startsWith("maps/") || mapFileName.startsWith("maps\\")) {
			return new File(dataFolder, mapFileName + ".png");
		}
		return new File(dataFolder, "maps/" + mapFileName + ".png");
	}

	private static byte[] loadOrGenerateBaseColors(File file) throws Exception {
		File cacheFile = new File(file.getParentFile(), file.getName() + ".bin");
		if (cacheFile.exists() && cacheFile.lastModified() >= file.lastModified()) {
			byte[] cached = readCache(cacheFile);
			if (cached != null) {
				return cached;
			}
		}

		BufferedImage image = ImageIO.read(file);
		if (image == null) {
			return new byte[128 * 128];
		}

		byte[] colors = floydSteinbergDithering(image);
		writeCache(cacheFile, colors);
		return colors;
	}

	private static byte[] readCache(File cacheFile) {
		try (DataInputStream input = new DataInputStream(new BufferedInputStream(new FileInputStream(cacheFile)))) {
			int version = input.readInt();
			if (version != CACHE_VERSION) {
				return null;
			}
			int length = input.readInt();
			if (length != 128 * 128) {
				return null;
			}
			byte[] data = new byte[length];
			input.readFully(data);
			return data;
		} catch (Exception ignored) {
			return null;
		}
	}

	private static void writeCache(File cacheFile, byte[] colors) {
		try (DataOutputStream output = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(cacheFile)))) {
			output.writeInt(CACHE_VERSION);
			output.writeInt(colors.length);
			output.write(colors);
		} catch (Exception ignored) {
		}
	}

	private static byte[] floydSteinbergDithering(BufferedImage img) {
		int w = img.getWidth();
		int h = img.getHeight();
		boolean[] transparent = new boolean[w * h];

		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int rgb = img.getRGB(x, y);
				int alpha = (rgb >> 24) & 0xFF;
				if (alpha < 16) {
					transparent[y * w + x] = true;
				}
			}
		}

		byte[] result = ImageFrameDithering.floydSteinbergDithering(img);
		if (result == null || result.length != w * h) {
			return new byte[128 * 128];
		}
		for (int i = 0; i < result.length; i++) {
			if (transparent[i]) {
				result[i] = 0;
			}
		}
		return result;
	}

	private byte[] rotateColors(byte[] source, int rotation) {
		if (source == null || source.length != 128 * 128) {
			return source;
		}

		int normalized = ((rotation % 360) + 360) % 360;
		if (normalized == 0) {
			return source;
		}

		byte[] result = new byte[source.length];
		for (int y = 0; y < 128; y++) {
			for (int x = 0; x < 128; x++) {
				int sourceIndex = y * 128 + x;
				int targetX = x;
				int targetY = y;

				if (normalized == 90) {
					targetX = 127 - y;
					targetY = x;
				} else if (normalized == 180) {
					targetX = 127 - x;
					targetY = 127 - y;
				} else if (normalized == 270) {
					targetX = y;
					targetY = 127 - x;
				}

				result[targetY * 128 + targetX] = source[sourceIndex];
			}
		}

		return result;
	}

	public String getLanguage() {
		return this.language;
	}

	public int getMapId() {
		return this.mapId;
	}

	public byte[] getColors() {
		return this.getColors(0L);
	}

	public byte[] getColors(long tick) {
		if (this.frames == null || this.frames.isEmpty()) {
			return new byte[128 * 128];
		}
		if (this.frames.size() == 1) {
			return this.frames.get(0);
		}
		long frameIndex = (tick / this.frameIntervalTicks) % this.frames.size();
		return this.frames.get((int) frameIndex);
	}

	public boolean isAnimated() {
		return this.frames != null && this.frames.size() > 1;
	}
}
