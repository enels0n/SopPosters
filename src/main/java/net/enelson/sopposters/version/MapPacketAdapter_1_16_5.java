package net.enelson.sopposters.version;

import java.lang.reflect.Constructor;
import java.util.Collections;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;

import net.enelson.sopli.lib.version.AbstractVersioned;

public class MapPacketAdapter_1_16_5 extends AbstractVersioned implements MapPacketAdapter {

	public MapPacketAdapter_1_16_5() {
		super("1.16.5");
	}

	@Override
	public PacketContainer createMapPacket(int mapId, byte[] colors) throws Exception {
		Class<?> packetClass = Class.forName("net.minecraft.server.v1_16_R3.PacketPlayOutMap");
		Constructor<?> constructor = packetClass.getDeclaredConstructor(
			int.class,
			byte.class,
			boolean.class,
			boolean.class,
			java.util.Collection.class,
			byte[].class,
			int.class,
			int.class,
			int.class,
			int.class
		);
		constructor.setAccessible(true);

		Object packet = constructor.newInstance(
			mapId,
			(byte) 3,
			false,
			false,
			Collections.emptyList(),
			colors,
			0,
			0,
			128,
			128
		);

		return new PacketContainer(PacketType.Play.Server.MAP, packet);
	}
}
