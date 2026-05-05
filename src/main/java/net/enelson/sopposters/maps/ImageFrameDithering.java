package net.enelson.sopposters.maps;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.LinkedHashSet;
import java.util.Set;

import org.bukkit.map.MapPalette;

final class ImageFrameDithering {

	private static final PaletteColor[] PALETTE = createPalette();

	private ImageFrameDithering() {
	}

	public static byte[] floydSteinbergDithering(BufferedImage image) {
		int width = image.getWidth();
		int height = image.getHeight();
		PaletteColor[][] buffer = new PaletteColor[height][width];

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				buffer[y][x] = new PaletteColor(new Color(image.getRGB(x, y), true));
			}
		}

		byte[] result = new byte[width * height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				PaletteColor oldColor = buffer[y][x];
				if (oldColor.transparent) {
					result[y * width + x] = 0;
					continue;
				}

				PaletteColor newColor = findClosestPaletteColor(oldColor);
				result[y * width + x] = MapPalette.matchColor(
					clampColor(newColor.red),
					clampColor(newColor.green),
					clampColor(newColor.blue)
				);

				PaletteColor error = oldColor.subtract(newColor);

				if (x + 1 < width) {
					buffer[y][x + 1] = buffer[y][x + 1].add(error.multiply(0.4375D));
				}
				if (x - 1 >= 0 && y + 1 < height) {
					buffer[y + 1][x - 1] = buffer[y + 1][x - 1].add(error.multiply(0.1875D));
				}
				if (y + 1 < height) {
					buffer[y + 1][x] = buffer[y + 1][x].add(error.multiply(0.3125D));
				}
				if (x + 1 < width && y + 1 < height) {
					buffer[y + 1][x + 1] = buffer[y + 1][x + 1].add(error.multiply(0.0625D));
				}
			}
		}

		return result;
	}

	private static PaletteColor findClosestPaletteColor(PaletteColor color) {
		double bestDistance = Double.MAX_VALUE;
		PaletteColor best = PALETTE[0];
		for (PaletteColor paletteColor : PALETTE) {
			double distance = paletteColor.distanceSquared(color);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = paletteColor;
			}
		}
		return best;
	}

	private static PaletteColor[] createPalette() {
		Set<PaletteColor> colors = new LinkedHashSet<PaletteColor>();
		for (int value = 0; value <= 255; value++) {
			try {
				byte colorIndex = (byte) value;
				Color color = MapPalette.getColor(colorIndex);
				if (color != null) {
					colors.add(new PaletteColor(color));
				}
			} catch (ArrayIndexOutOfBoundsException ignored) {
			} catch (IndexOutOfBoundsException ignored) {
			} catch (IllegalArgumentException ignored) {
			}
		}
		return colors.toArray(new PaletteColor[0]);
	}

	private static int clampColor(int value) {
		return Math.max(0, Math.min(255, value));
	}

	private static final class PaletteColor {
		private final int red;
		private final int green;
		private final int blue;
		private final boolean transparent;

		private PaletteColor(Color color) {
			this.red = color.getRed();
			this.green = color.getGreen();
			this.blue = color.getBlue();
			this.transparent = color.getAlpha() < 128;
		}

		private PaletteColor(int red, int green, int blue, boolean transparent) {
			this.red = red;
			this.green = green;
			this.blue = blue;
			this.transparent = transparent;
		}

		private PaletteColor add(PaletteColor other) {
			if (this.transparent) {
				return this;
			}
			return new PaletteColor(this.red + other.red, this.green + other.green, this.blue + other.blue, false);
		}

		private PaletteColor subtract(PaletteColor other) {
			return new PaletteColor(this.red - other.red, this.green - other.green, this.blue - other.blue, false);
		}

		private PaletteColor multiply(double factor) {
			return new PaletteColor(
				(int) Math.round(this.red * factor),
				(int) Math.round(this.green * factor),
				(int) Math.round(this.blue * factor),
				this.transparent
			);
		}

		private double distanceSquared(PaletteColor other) {
			int dr = this.red - other.red;
			int dg = this.green - other.green;
			int db = this.blue - other.blue;
			return dr * dr + dg * dg + db * db;
		}

		@Override
		public boolean equals(Object object) {
			if (this == object) {
				return true;
			}
			if (!(object instanceof PaletteColor)) {
				return false;
			}
			PaletteColor other = (PaletteColor) object;
			return this.red == other.red && this.green == other.green && this.blue == other.blue && this.transparent == other.transparent;
		}

		@Override
		public int hashCode() {
			int result = this.red;
			result = 31 * result + this.green;
			result = 31 * result + this.blue;
			result = 31 * result + (this.transparent ? 1 : 0);
			return result;
		}
	}
}
