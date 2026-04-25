package net.enelson.sopposters.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import net.enelson.sopposters.SopPosters;

public class QuitHandler implements Listener {

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		SopPosters.getInstance().getMapManager().clearPlayerState(event.getPlayer());
	}
}
