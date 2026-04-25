package net.enelson.sopposters.maps;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import me.clip.placeholderapi.PlaceholderAPI;
import net.enelson.sopposters.SopPosters;

public class Action {
	
	private String name;
	private List<String> commands;
	
	public Action(String name, List<String> commands) {
		this.name = name;
		this.commands = commands;
	}
	
	public void execute(Player player) {
		for(String command : this.commands) {
			this.run(command, player);
		}
	}
	
	private void run(String command, Player player) {
		CommandSender sender = null;
		if (command.startsWith("[console] ")) {
			command = command.replaceFirst("\\[console\\] ", "");
			sender = Bukkit.getConsoleSender();
		}
		else if (command.startsWith("[player] ")) {
			command = command.replaceFirst("\\[player\\] ", "");
			sender =  player;
		}
		
		if(sender == null) {
			SopPosters.getInstance().getLogger().warning("Missing command type: " + command);
			return;
		}
		Bukkit.dispatchCommand(sender, PlaceholderAPI.setPlaceholders(player, command));
	}

	public String getName() {
		return this.name;
	}
}

