package net.enelson.sopposters.version;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.utility.MinecraftReflection;

import net.enelson.sopli.lib.version.AbstractVersioned;

abstract class AbstractVirtualFrameAdapter extends AbstractVersioned implements VirtualFrameAdapter {

	protected AbstractVirtualFrameAdapter(String version) {
		super(version);
	}

	@Override
	public void spawnFrame(Player player, Location location, int direction, ItemStack item, int entityId, UUID uuid) throws Exception {
		Object virtualFrame = this.createVirtualItemFrame(location, direction, entityId, uuid, item);
		Object spawnPacket = this.createSpawnPacket(virtualFrame, location, direction);
		Object metadataPacket = this.createMetadataPacket(entityId, virtualFrame);
		this.sendPacket(player, spawnPacket);
		this.sendPacket(player, metadataPacket);
	}

	@Override
	public void destroyFrame(Player player, int entityId) throws Exception {
		this.sendPacket(player, this.createDestroyPacket(entityId));
	}

	protected abstract Object createVirtualItemFrame(Location location, int direction, int entityId, UUID uuid, ItemStack item) throws Exception;

	protected abstract Object createSpawnPacket(Object virtualFrame, Location location, int direction) throws Exception;

	protected abstract Object createMetadataPacket(int entityId, Object virtualFrame) throws Exception;

	protected abstract Object createDestroyPacket(int entityId) throws Exception;

	protected PacketContainer wrapSpawnPacket(Object packet) {
		return new PacketContainer(PacketType.Play.Server.SPAWN_ENTITY, packet);
	}

	protected PacketContainer wrapMetadataPacket(Object packet) {
		return new PacketContainer(PacketType.Play.Server.ENTITY_METADATA, packet);
	}

	protected PacketContainer wrapDestroyPacket(Object packet) {
		return new PacketContainer(PacketType.Play.Server.ENTITY_DESTROY, packet);
	}

	protected Object getWorldHandle(Location location) throws Exception {
		return location.getWorld().getClass().getMethod("getHandle").invoke(location.getWorld());
	}

	protected Object toNmsItemStack(ItemStack item) {
		return MinecraftReflection.getMinecraftItemStack(item);
	}

	protected void sendPacket(Player player, Object packet) throws Exception {
		Object handle = player.getClass().getMethod("getHandle").invoke(player);
		Object connection = this.resolveConnection(handle);
		Method sendPacketMethod = this.findSingleArgumentMethod(connection.getClass(), "sendPacket", "send");
		if (sendPacketMethod == null) {
			throw new NoSuchMethodException("Unable to find packet sender on " + connection.getClass().getName());
		}
		sendPacketMethod.setAccessible(true);
		sendPacketMethod.invoke(connection, packet);
	}

	private Object resolveConnection(Object handle) throws Exception {
		Field direct = this.findField(handle.getClass(), "playerConnection", "connection", "c");
		if (direct != null) {
			direct.setAccessible(true);
			Object value = direct.get(handle);
			if (value != null) {
				return value;
			}
		}

		for (Field field : handle.getClass().getDeclaredFields()) {
			field.setAccessible(true);
			Object value = field.get(handle);
			if (value == null) {
				continue;
			}
			String typeName = value.getClass().getName();
			if (typeName.contains("PlayerConnection") || typeName.contains("ServerGamePacketListenerImpl")) {
				return value;
			}
		}
		throw new NoSuchFieldException("Unable to resolve player connection for " + handle.getClass().getName());
	}

	protected Field findField(Class<?> type, String... names) {
		for (String name : names) {
			try {
				return type.getDeclaredField(name);
			} catch (NoSuchFieldException ignored) {
			}
		}
		return null;
	}

	protected Method findMethod(Class<?> type, String preferredName, Class<?>... parameterTypes) {
		try {
			Method method = type.getMethod(preferredName, parameterTypes);
			method.setAccessible(true);
			return method;
		} catch (NoSuchMethodException ignored) {
		}
		try {
			Method method = type.getDeclaredMethod(preferredName, parameterTypes);
			method.setAccessible(true);
			return method;
		} catch (NoSuchMethodException ignored) {
		}
		return null;
	}

	protected Method findCompatibleMethod(Class<?> type, String[] preferredNames, Object... args) {
		for (String preferredName : preferredNames) {
			for (Method method : type.getMethods()) {
				if (!method.getName().equals(preferredName)) {
					continue;
				}
				if (this.isCompatible(method.getParameterTypes(), args)) {
					method.setAccessible(true);
					return method;
				}
			}
			for (Method method : type.getDeclaredMethods()) {
				if (!method.getName().equals(preferredName)) {
					continue;
				}
				if (this.isCompatible(method.getParameterTypes(), args)) {
					method.setAccessible(true);
					return method;
				}
			}
		}
		return null;
	}

	protected Constructor<?> findCompatibleConstructor(Class<?> type, Object... args) {
		for (Constructor<?> constructor : type.getConstructors()) {
			if (this.isCompatible(constructor.getParameterTypes(), args)) {
				constructor.setAccessible(true);
				return constructor;
			}
		}
		for (Constructor<?> constructor : type.getDeclaredConstructors()) {
			if (this.isCompatible(constructor.getParameterTypes(), args)) {
				constructor.setAccessible(true);
				return constructor;
			}
		}
		return null;
	}

	private boolean isCompatible(Class<?>[] parameterTypes, Object[] args) {
		if (parameterTypes.length != args.length) {
			return false;
		}
		for (int i = 0; i < parameterTypes.length; i++) {
			if (!this.isCompatible(parameterTypes[i], args[i])) {
				return false;
			}
		}
		return true;
	}

	private boolean isCompatible(Class<?> parameterType, Object arg) {
		if (arg == null) {
			return !parameterType.isPrimitive();
		}
		Class<?> argType = arg.getClass();
		if (parameterType.isPrimitive()) {
			if (parameterType == boolean.class) {
				return argType == Boolean.class;
			}
			if (parameterType == int.class) {
				return Number.class.isAssignableFrom(argType);
			}
			if (parameterType == byte.class) {
				return Number.class.isAssignableFrom(argType);
			}
			if (parameterType == double.class) {
				return Number.class.isAssignableFrom(argType);
			}
			if (parameterType == float.class) {
				return Number.class.isAssignableFrom(argType);
			}
			if (parameterType == long.class) {
				return Number.class.isAssignableFrom(argType);
			}
			if (parameterType == short.class) {
				return Number.class.isAssignableFrom(argType);
			}
			if (parameterType == char.class) {
				return argType == Character.class;
			}
			return false;
		}
		return parameterType.isAssignableFrom(argType);
	}

	private Method findSingleArgumentMethod(Class<?> type, String... preferredNames) {
		for (String preferredName : preferredNames) {
			for (Method method : type.getMethods()) {
				if (method.getName().equals(preferredName) && method.getParameterTypes().length == 1) {
					return method;
				}
			}
			for (Method method : type.getDeclaredMethods()) {
				if (method.getName().equals(preferredName) && method.getParameterTypes().length == 1) {
					return method;
				}
			}
		}
		for (Method method : type.getMethods()) {
			if (method.getParameterTypes().length == 1) {
				Class<?> parameterType = method.getParameterTypes()[0];
				if (parameterType.getName().contains("Packet")) {
					return method;
				}
			}
		}
		for (Method method : type.getDeclaredMethods()) {
			if (method.getParameterTypes().length == 1) {
				Class<?> parameterType = method.getParameterTypes()[0];
				if (parameterType.getName().contains("Packet")) {
					return method;
				}
			}
		}
		return null;
	}

	protected String resolveDirectionName(int direction) {
		switch (direction) {
			case 0:
				return BlockFace.DOWN.name();
			case 1:
				return BlockFace.UP.name();
			case 2:
				return BlockFace.NORTH.name();
			case 3:
				return BlockFace.SOUTH.name();
			case 4:
				return BlockFace.WEST.name();
			case 5:
				return BlockFace.EAST.name();
			default:
				return BlockFace.NORTH.name();
		}
	}
}
