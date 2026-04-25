package net.enelson.sopposters.listeners;

import org.bukkit.plugin.Plugin;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;

public class Test extends PacketAdapter {

    public Test(Plugin plugin) {
        super(plugin, ListenerPriority.NORMAL, PacketType.Play.Server.SPAWN_ENTITY, PacketType.Play.Server.ENTITY_METADATA);
        System.out.println("Р·Р°РїСѓС‰РµРЅРѕ");
    }

    @Override
    public void onPacketSending(PacketEvent e) {
        try {
            PacketContainer packet = e.getPacket();
            if(packet.getEntityTypeModifier().size() == 0 || !packet.getEntityTypeModifier().read(0).toString().equals("ITEM_FRAME"))
            	return;
            

            System.out.println(packet.getType());
            System.out.println("getDoubles: " + packet.getDoubles().getValues());
            System.out.println("getBytes: " + packet.getBytes().getValues());

        } catch (IllegalStateException ignored) {
            System.out.println("СЃР»РѕРјР°Р»РѕСЃСЏ");
        }
    }
}


