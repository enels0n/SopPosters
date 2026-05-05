package net.enelson.sopposters.version;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

public class VirtualFrameAdapter_1_16_5 extends AbstractVirtualFrameAdapter {

	public VirtualFrameAdapter_1_16_5() {
		super("1.16.5");
	}

	@Override
	protected Object createVirtualItemFrame(Location location, int direction, int entityId, UUID uuid, ItemStack item) throws Exception {
		Object worldHandle = this.getWorldHandle(location);
		Class<?> blockPositionClass = Class.forName("net.minecraft.server.v1_16_R3.BlockPosition");
		Constructor<?> blockPositionConstructor = blockPositionClass.getConstructor(int.class, int.class, int.class);
		Object blockPosition = blockPositionConstructor.newInstance(
			Integer.valueOf(location.getBlockX()),
			Integer.valueOf(location.getBlockY()),
			Integer.valueOf(location.getBlockZ())
		);

		Class<?> enumDirectionClass = Class.forName("net.minecraft.server.v1_16_R3.EnumDirection");
		Object enumDirection = Enum.valueOf((Class<Enum>) enumDirectionClass.asSubclass(Enum.class), this.resolveDirectionName(direction));

		Class<?> entityItemFrameClass = Class.forName("net.minecraft.server.v1_16_R3.EntityItemFrame");
		Constructor<?> constructor = entityItemFrameClass.getConstructor(
			Class.forName("net.minecraft.server.v1_16_R3.World"),
			blockPositionClass,
			enumDirectionClass
		);
		Object entityItemFrame = constructor.newInstance(worldHandle, blockPosition, enumDirection);

		Method setEntityId = entityItemFrameClass.getMethod("e", int.class);
		setEntityId.invoke(entityItemFrame, Integer.valueOf(entityId));
		Method setUuid = entityItemFrameClass.getMethod("a_", UUID.class);
		setUuid.invoke(entityItemFrame, uuid);
		Method setInvisible = entityItemFrameClass.getMethod("setInvisible", boolean.class);
		setInvisible.invoke(entityItemFrame, Boolean.TRUE);
		Method setItem = entityItemFrameClass.getMethod("setItem", Class.forName("net.minecraft.server.v1_16_R3.ItemStack"));
		setItem.invoke(entityItemFrame, this.toNmsItemStack(item));

		return entityItemFrame;
	}

	@Override
	protected Object createSpawnPacket(Object virtualFrame, Location location, int direction) throws Exception {
		Method createSpawnPacket = virtualFrame.getClass().getMethod("P");
		return createSpawnPacket.invoke(virtualFrame);
	}

	@Override
	protected Object createMetadataPacket(int entityId, Object virtualFrame) throws Exception {
		Class<?> packetClass = Class.forName("net.minecraft.server.v1_16_R3.PacketPlayOutEntityMetadata");
		Class<?> dataWatcherClass = Class.forName("net.minecraft.server.v1_16_R3.DataWatcher");
		Method getDataWatcher = virtualFrame.getClass().getMethod("getDataWatcher");
		Object dataWatcher = getDataWatcher.invoke(virtualFrame);
		Constructor<?> constructor = packetClass.getConstructor(int.class, dataWatcherClass, boolean.class);
		return constructor.newInstance(Integer.valueOf(entityId), dataWatcher, Boolean.TRUE);
	}

	@Override
	protected Object createDestroyPacket(int entityId) throws Exception {
		Class<?> packetClass = Class.forName("net.minecraft.server.v1_16_R3.PacketPlayOutEntityDestroy");
		Constructor<?> constructor = packetClass.getConstructor(int[].class);
		return constructor.newInstance(new int[] { entityId });
	}
}
