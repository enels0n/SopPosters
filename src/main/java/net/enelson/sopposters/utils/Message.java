package net.enelson.sopposters.utils;

import org.bukkit.entity.Player;

import me.clip.placeholderapi.PlaceholderAPI;
import net.enelson.sopposters.SopPosters;
import net.md_5.bungee.api.ChatColor;

public enum Message {

	test("test", "test");
	
	private String path;
	private String message;
	
	Message(String path, String message) {
		this.path = path;
		this.message = message;
	}
	
	public String getMessage() {
		String result = SopPosters.getInstance().getConfigManager().getLocale().getString(this.path);
		if(result != null) return result;
		return this.message;
	}
	
	public String getDefautMessage() {
		return this.message;
	}
	
	public String getMessageWithPlaceholders(Player player) {
		return ChatColor.translateAlternateColorCodes('&', PlaceholderAPI.setPlaceholders(player, this.getMessage()));
	}
	
	public static void updateLocaleFile() {
		for(Message message : Message.values()) {
			if(SopPosters.getInstance().getConfigManager().getLocale().get(message.path) == null) {
				SopPosters.getInstance().getConfigManager().getLocale().set(message.path, message.message);
			}
		}
		SopPosters.getInstance().getConfigManager().updateLocale();
	}
}

