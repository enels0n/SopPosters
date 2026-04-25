package net.enelson.sopposters.listeners;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import net.enelson.sopposters.SopPosters;

public class JoinHandler implements Listener {

	@EventHandler
	public void onJoin(PlayerJoinEvent e) {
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

