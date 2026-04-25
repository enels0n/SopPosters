package net.enelson.sopposters.listeners;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

import net.enelson.sopposters.SopPosters;

public class ChangeWorldHandler implements Listener {

	@EventHandler
	public void onJoin(PlayerChangedWorldEvent e) {
		Player player = e.getPlayer();
		
		Bukkit.getScheduler().runTaskLater(SopPosters.getInstance(), new Runnable() {
			@Override
			public void run() {
				if(player != null && player.isOnline())
					SopPosters.getInstance().getMapManager().updatePlayerMaps(e.getPlayer());
			}
		}, 20);
	}
}

