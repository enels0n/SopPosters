package net.enelson.sopposters.version;

import java.lang.reflect.Constructor;
import java.util.Collections;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;

import net.enelson.sopli.lib.version.AbstractVersioned;

abstract class AbstractModernMapPacketAdapter extends AbstractVersioned implements MapPacketAdapter {

	protected AbstractModernMapPacketAdapter(String version) {
		super(version);
	}

	@Override
	public PacketContainer createMapPacket(int mapId, byte[] colors) throws Exception {
		Class<?> mapIdClass = Class.forName("net.minecraft.world.level.saveddata.maps.MapId");
		Constructor<?> mapIdConstructor = mapIdClass.getDeclaredConstructor(int.class);
		mapIdConstructor.setAccessible(true);
		Object mapIdObject = mapIdConstructor.newInstance(mapId);

		Object packet = this.createModernPacket(mapIdClass, mapIdObject, colors);
		if (packet == null) {
			packet = this.createLegacyPacket(mapIdClass, mapIdObject, colors);
		}
		if (packet == null) {
			throw new NoSuchMethodException("No compatible map packet constructor found for this 1.21 runtime");
		}

		return new PacketContainer(PacketType.Play.Server.MAP, packet);
	}

	private Object createModernPacket(Class<?> mapIdClass, Object mapIdObject, byte[] colors) throws Exception {
		try {
			Class<?> patchClass = Class.forName("net.minecraft.world.level.saveddata.maps.MapItemSavedData$MapPatch");
			Constructor<?> patchConstructor = patchClass.getDeclaredConstructor(
				int.class,
				int.class,
				int.class,
				int.class,
				byte[].class
			);
			patchConstructor.setAccessible(true);
			Object patch = patchConstructor.newInstance(0, 0, 128, 128, colors);

			Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.ClientboundMapItemDataPacket");
			Constructor<?> packetConstructor = packetClass.getDeclaredConstructor(
				mapIdClass,
				byte.class,
				boolean.class,
				java.util.Collection.class,
				patchClass
			);
			packetConstructor.setAccessible(true);
			return packetConstructor.newInstance(
				mapIdObject,
				(byte) 3,
				false,
				Collections.emptyList(),
				patch
			);
		} catch (ClassNotFoundException | NoSuchMethodException ignored) {
			return null;
		}
	}

	private Object createLegacyPacket(Class<?> mapIdClass, Object mapIdObject, byte[] colors) throws Exception {
		try {
			Class<?> patchClass = Class.forName("net.minecraft.world.level.saveddata.maps.WorldMap$b");
			Constructor<?> patchConstructor = patchClass.getDeclaredConstructor(
				int.class,
				int.class,
				int.class,
				int.class,
				byte[].class
			);
			patchConstructor.setAccessible(true);
			Object patch = patchConstructor.newInstance(0, 0, 128, 128, colors);

			Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.PacketPlayOutMap");
			Constructor<?> packetConstructor = packetClass.getDeclaredConstructor(
				mapIdClass,
				byte.class,
				boolean.class,
				java.util.Collection.class,
				patchClass
			);
			packetConstructor.setAccessible(true);
			return packetConstructor.newInstance(
				mapIdObject,
				(byte) 3,
				false,
				Collections.emptyList(),
				patch
			);
		} catch (ClassNotFoundException | NoSuchMethodException ignored) {
			return null;
		}
	}
}
