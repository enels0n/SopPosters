package net.enelson.sopposters.version;

import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public interface VirtualFrameAdapter {

	void spawnFrame(Player player, Location location, int direction, ItemStack item, int entityId, UUID uuid) throws Exception;

	void destroyFrame(Player player, int entityId) throws Exception;
}
