package net.enelson.sopposters.utils;

import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public class Utils {

	public static int getDirection(String facing) {
		switch (facing.toUpperCase()) {
			case "DOWN":
				return 0;
			case "UP":
				return 1;
			case "NORTH":
				return 2;
			case "SOUTH":
				return 3;
			case "WEST":
				return 4;
			case "EAST":
				return 5;
		}
		return 6;
	}

	public static String resolveFacing(org.bukkit.entity.Player player, String facing) {
		if (!"AUTO".equalsIgnoreCase(facing)) {
			return facing.toUpperCase();
		}

		float pitch = player.getLocation().getPitch();
		if (pitch <= -60.0F) {
			return "DOWN";
		}
		if (pitch >= 60.0F) {
			return "UP";
		}

		float yaw = player.getLocation().getYaw();
		yaw = (yaw % 360 + 360) % 360;

		if (yaw >= 45.0F && yaw < 135.0F) {
			return "WEST";
		}
		if (yaw >= 135.0F && yaw < 225.0F) {
			return "NORTH";
		}
		if (yaw >= 225.0F && yaw < 315.0F) {
			return "EAST";
		}
		return "SOUTH";
	}

	public static int parseRotation(String raw) {
		if (raw == null || raw.isEmpty()) {
			return 0;
		}

		if ("cw".equalsIgnoreCase(raw) || "right".equalsIgnoreCase(raw)) {
			return 90;
		}
		if ("ccw".equalsIgnoreCase(raw) || "left".equalsIgnoreCase(raw)) {
			return 270;
		}

		try {
			return normalizeRotation(Integer.parseInt(raw));
		} catch (NumberFormatException ignored) {
			return 0;
		}
	}

	public static boolean looksLikeRotation(String raw) {
		if (raw == null || raw.isEmpty()) {
			return false;
		}
		if ("cw".equalsIgnoreCase(raw) || "ccw".equalsIgnoreCase(raw) || "left".equalsIgnoreCase(raw) || "right".equalsIgnoreCase(raw)) {
			return true;
		}
		try {
			Integer.parseInt(raw);
			return true;
		} catch (NumberFormatException ignored) {
			return false;
		}
	}

	public static int normalizeRotation(int rotation) {
		int normalized = ((rotation % 360) + 360) % 360;
		if (normalized == 90 || normalized == 180 || normalized == 270) {
			return normalized;
		}
		return 0;
	}

	public static Location getLocation(String world, Map<?, ?> coords) {
		double x = coords.containsKey("px") ? getDouble(coords, "px") : getDouble(coords, "x");
		double y = coords.containsKey("py") ? getDouble(coords, "py") : getDouble(coords, "y");
		double z = coords.containsKey("pz") ? getDouble(coords, "pz") : getDouble(coords, "z");

		World w = Bukkit.getWorld(world);
		return new Location(w, x, y, z);
	}

	private static double getDouble(Map<?, ?> coords, String key) {
		Object value = coords.get(key);
		if (value instanceof Number) {
			return ((Number) value).doubleValue();
		}
		return 0.0D;
	}
}

