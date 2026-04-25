package net.enelson.sopposters.version;

import com.comphenix.protocol.events.PacketContainer;

public interface MapPacketAdapter {

	PacketContainer createMapPacket(int mapId, byte[] colors) throws Exception;
}
