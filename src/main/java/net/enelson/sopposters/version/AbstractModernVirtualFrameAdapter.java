package net.enelson.sopposters.version;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

abstract class AbstractModernVirtualFrameAdapter extends AbstractVirtualFrameAdapter {

	protected AbstractModernVirtualFrameAdapter(String version) {
		super(version);
	}

	@Override
	protected Object createVirtualItemFrame(Location location, int direction, int entityId, UUID uuid, ItemStack item) throws Exception {
		Object worldHandle = this.getWorldHandle(location);
		Class<?> blockPosClass = Class.forName("net.minecraft.core.BlockPos");
		Constructor<?> blockPosConstructor = blockPosClass.getConstructor(int.class, int.class, int.class);
		Object blockPos = blockPosConstructor.newInstance(
			Integer.valueOf(location.getBlockX()),
			Integer.valueOf(location.getBlockY()),
			Integer.valueOf(location.getBlockZ())
		);

		Class<?> directionClass = Class.forName("net.minecraft.core.Direction");
		Object enumDirection = Enum.valueOf((Class<Enum>) directionClass.asSubclass(Enum.class), this.resolveDirectionName(direction));

		Class<?> itemFrameClass = Class.forName("net.minecraft.world.entity.decoration.ItemFrame");
		Constructor<?> constructor = this.findCompatibleConstructor(itemFrameClass, worldHandle, blockPos, enumDirection);
		if (constructor == null) {
			throw new NoSuchMethodException("No compatible ItemFrame constructor found for modern runtime");
		}
		Object entityItemFrame = constructor.newInstance(worldHandle, blockPos, enumDirection);

		Method setId = this.findCompatibleMethod(itemFrameClass, new String[] { "setId", "e" }, Integer.valueOf(entityId));
		if (setId != null) {
			setId.invoke(entityItemFrame, Integer.valueOf(entityId));
		}

		Method setUuid = this.findCompatibleMethod(itemFrameClass, new String[] { "setUUID", "setUuid", "a_", "b" }, uuid);
		if (setUuid != null) {
			setUuid.invoke(entityItemFrame, uuid);
		}

		Method setInvisible = this.findCompatibleMethod(itemFrameClass, new String[] { "setInvisible" }, Boolean.TRUE);
		if (setInvisible != null) {
			setInvisible.invoke(entityItemFrame, Boolean.TRUE);
		}

		Method setItem = this.findCompatibleMethod(itemFrameClass, new String[] { "setItem" }, this.toNmsItemStack(item), Boolean.FALSE);
		if (setItem != null) {
			setItem.invoke(entityItemFrame, this.toNmsItemStack(item), Boolean.FALSE);
		} else {
			setItem = this.findCompatibleMethod(itemFrameClass, new String[] { "setItem" }, this.toNmsItemStack(item));
			if (setItem == null) {
				throw new NoSuchMethodException("No compatible setItem method found for modern ItemFrame");
			}
			setItem.invoke(entityItemFrame, this.toNmsItemStack(item));
		}

		return entityItemFrame;
	}

	@Override
	protected Object createSpawnPacket(Object virtualFrame, Location location, int direction) throws Exception {
		Method method = this.findCompatibleMethod(virtualFrame.getClass(), new String[] { "getAddEntityPacket", "P" });
		if (method == null) {
			try {
				Object trackerEntry = this.createTrackerEntry(virtualFrame, location);
				method = this.findCompatibleMethod(virtualFrame.getClass(), new String[] { "getAddEntityPacket", "P", "m_5654_" }, trackerEntry);
				if (method != null) {
					return method.invoke(virtualFrame, trackerEntry);
				}
			} catch (NoSuchMethodException ignored) {
				// Some modern runtimes changed ServerEntity construction. Fall through to other spawn packet strategies.
			}
		}
		if (method == null) {
			method = this.findZeroArgumentPacketMethod(virtualFrame.getClass());
		}
		if (method != null) {
			return method.invoke(virtualFrame);
		}
		return this.createDirectSpawnPacket(virtualFrame, location, direction);
	}

	@Override
	protected Object createMetadataPacket(int entityId, Object virtualFrame) throws Exception {
		Method getEntityData = this.findCompatibleMethod(virtualFrame.getClass(), new String[] { "getEntityData", "ai", "aj", "getDataWatcher" });
		if (getEntityData == null) {
			throw new NoSuchMethodException("No compatible modern entity data method found");
		}
		Object entityData = getEntityData.invoke(virtualFrame);

		Method packData = this.findCompatibleMethod(entityData.getClass(), new String[] { "packAll", "getNonDefaultValues", "c", "packDirty" });
		if (packData == null) {
			throw new NoSuchMethodException("No compatible modern entity metadata packer found");
		}
		Object packed = packData.invoke(entityData);
		if (!(packed instanceof List)) {
			throw new IllegalStateException("Modern entity metadata packer did not return a List");
		}

		try {
			Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket");
			Constructor<?> constructor = packetClass.getConstructor(int.class, List.class);
			return constructor.newInstance(Integer.valueOf(entityId), packed);
		} catch (ClassNotFoundException ignored) {
			Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.PacketPlayOutEntityMetadata");
			Constructor<?> constructor = packetClass.getConstructor(int.class, List.class);
			return constructor.newInstance(Integer.valueOf(entityId), packed);
		}
	}

	@Override
	protected Object createDestroyPacket(int entityId) throws Exception {
		try {
			Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket");
			Constructor<?> constructor = packetClass.getConstructor(int[].class);
			return constructor.newInstance(new int[] { entityId });
		} catch (ClassNotFoundException ignored) {
			Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.PacketPlayOutEntityDestroy");
			Constructor<?> constructor = packetClass.getConstructor(int[].class);
			return constructor.newInstance(new int[] { entityId });
		}
	}

	private Object createDirectSpawnPacket(Object virtualFrame, Location location, int direction) throws Exception {
		Class<?> packetClass;
		try {
			packetClass = Class.forName("net.minecraft.network.protocol.game.ClientboundAddEntityPacket");
		} catch (ClassNotFoundException ignored) {
			packetClass = Class.forName("net.minecraft.network.protocol.game.PacketPlayOutSpawnEntity");
		}

		Class<?> entityClass = Class.forName("net.minecraft.world.entity.Entity");
		Class<?> blockPosClass = Class.forName("net.minecraft.core.BlockPos");
		Constructor<?> blockPosConstructor = blockPosClass.getConstructor(int.class, int.class, int.class);
		Object blockPos = blockPosConstructor.newInstance(
				Integer.valueOf(location.getBlockX()),
				Integer.valueOf(location.getBlockY()),
				Integer.valueOf(location.getBlockZ())
		);

		Constructor<?> constructor = this.findCompatibleConstructor(packetClass, virtualFrame, Integer.valueOf(direction), blockPos);
		if (constructor != null) {
			return constructor.newInstance(virtualFrame, Integer.valueOf(direction), blockPos);
		}

		constructor = this.findCompatibleConstructor(packetClass, entityClass.cast(virtualFrame), Integer.valueOf(direction), blockPos);
		if (constructor != null) {
			return constructor.newInstance(entityClass.cast(virtualFrame), Integer.valueOf(direction), blockPos);
		}

		throw new NoSuchMethodException("No compatible modern spawn packet method found");
	}

	private Object createTrackerEntry(Object virtualFrame, Location location) throws Exception {
		Object worldHandle = this.getWorldHandle(location);
		Class<?> serverEntityClass = Class.forName("net.minecraft.server.level.ServerEntity");
		Class<?> synchronizerClass = this.findNestedClass(serverEntityClass, "Synchronizer");

		Object packetSender;
		if (synchronizerClass != null) {
			packetSender = Proxy.newProxyInstance(
					synchronizerClass.getClassLoader(),
					new Class<?>[] { synchronizerClass },
					new NoOpInvocationHandler()
			);
		} else {
			packetSender = (Consumer<Object>) packet -> {
			};
		}

		Constructor<?> constructor = this.findCompatibleConstructor(
				serverEntityClass,
				worldHandle,
				virtualFrame,
				Integer.valueOf(0),
				Boolean.FALSE,
				packetSender
		);
		if (constructor == null) {
			throw new NoSuchMethodException("No compatible ServerEntity constructor found for modern runtime");
		}
		return constructor.newInstance(worldHandle, virtualFrame, Integer.valueOf(0), Boolean.FALSE, packetSender);
	}

	private Method findZeroArgumentPacketMethod(Class<?> type) {
		Method preferred = this.findZeroArgumentPacketMethod(type, true);
		if (preferred != null) {
			return preferred;
		}
		return this.findZeroArgumentPacketMethod(type, false);
	}

	private Method findZeroArgumentPacketMethod(Class<?> type, boolean preferredOnly) {
		Class<?> current = type;
		Method fallback = null;
		while (current != null && current != Object.class) {
			for (Method method : current.getDeclaredMethods()) {
				if (method.getParameterTypes().length != 0) {
					continue;
				}
				Class<?> returnType = method.getReturnType();
				if (returnType == Void.TYPE) {
					continue;
				}
				String returnTypeName = returnType.getName();
				if (!returnTypeName.contains("Packet")) {
					continue;
				}
				boolean preferred = returnTypeName.contains("ClientboundAddEntityPacket")
						|| returnTypeName.contains("PacketPlayOutSpawnEntity")
						|| returnTypeName.contains("PacketPlayOutSpawnEntityLiving")
						|| returnTypeName.contains("ClientboundAddMobPacket");
				if (preferred) {
					method.setAccessible(true);
					return method;
				}
				if (!preferredOnly && fallback == null
						&& (returnTypeName.contains("network.protocol.game") || returnTypeName.contains("protocol.game"))) {
					fallback = method;
				}
			}
			current = current.getSuperclass();
		}
		if (fallback != null) {
			fallback.setAccessible(true);
		}
		return fallback;
	}

	private Class<?> findNestedClass(Class<?> owner, String simpleName) {
		for (Class<?> nested : owner.getDeclaredClasses()) {
			if (nested.getSimpleName().equals(simpleName)) {
				return nested;
			}
		}
		return null;
	}

	private static final class NoOpInvocationHandler implements InvocationHandler {

		@Override
		public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
			Class<?> returnType = method.getReturnType();
			if (returnType == Boolean.TYPE) {
				return Boolean.FALSE;
			}
			if (returnType == Integer.TYPE) {
				return Integer.valueOf(0);
			}
			if (returnType == Long.TYPE) {
				return Long.valueOf(0L);
			}
			if (returnType == Float.TYPE) {
				return Float.valueOf(0.0F);
			}
			if (returnType == Double.TYPE) {
				return Double.valueOf(0.0D);
			}
			if (returnType == Short.TYPE) {
				return Short.valueOf((short) 0);
			}
			if (returnType == Byte.TYPE) {
				return Byte.valueOf((byte) 0);
			}
			if (returnType == Character.TYPE) {
				return Character.valueOf('\0');
			}
			return null;
		}
	}
}
