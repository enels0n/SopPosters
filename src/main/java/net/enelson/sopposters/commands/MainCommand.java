package net.enelson.sopposters.commands;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import net.enelson.sopposters.SopPosters;
import net.enelson.sopposters.posters.PosterDefinition;
import net.enelson.sopposters.posters.PosterType;

public class MainCommand implements CommandExecutor, TabCompleter {

	private static final List<String> ROOT_SUBCOMMANDS = Arrays.asList("update", "reload", "cut", "get", "remove");
	private static final List<String> POSTER_TYPES = Arrays.asList("localized", "static", "animated");

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!this.hasAdminPermission(sender)) {
			return true;
		}

		if (args.length == 1 && !"reload".equalsIgnoreCase(args[0]) && !"cut".equalsIgnoreCase(args[0])
				&& !"get".equalsIgnoreCase(args[0]) && !"remove".equalsIgnoreCase(args[0]) && !"update".equalsIgnoreCase(args[0])) {
			return handleUpdate(sender, args[0]);
		}

		if (args.length >= 1 && "update".equalsIgnoreCase(args[0])) {
			if (args.length < 2) {
				sender.sendMessage("Usage: /langmap update <player>");
				return true;
			}
			return handleUpdate(sender, args[1]);
		}

		if (args.length == 1 && "reload".equalsIgnoreCase(args[0])) {
			SopPosters.getInstance().reloadPlugin();
			sender.sendMessage("SopPosters reloaded.");
			return true;
		}

		if (args.length >= 2 && "cut".equalsIgnoreCase(args[0])) {
			return handleCut(sender, args);
		}

		if (args.length >= 2 && "get".equalsIgnoreCase(args[0])) {
			return handleGet(sender, args);
		}

		if (args.length == 2 && "remove".equalsIgnoreCase(args[0])) {
			SopPosters.getInstance().getConfigManager().getConfigs().set("stands." + args[1], null);
			SopPosters.getInstance().getConfigManager().saveConfigs();
			SopPosters.getInstance().getMapManager().removeStand(args[1]);
			sender.sendMessage("Stand removed: " + args[1]);
			return true;
		}

		sender.sendMessage("/langmap update <player>");
		sender.sendMessage("/langmap reload");
		sender.sendMessage("/langmap cut <posterId>");
		sender.sendMessage("/langmap cut <localized|static|animated> <posterId> [frameIntervalTicks]");
		sender.sendMessage("Animated sources: <posterId>.gif or <posterId>-frame1.png, <posterId>-frame2.png, ...");
		sender.sendMessage("/langmap get <posterId> [action]");
		sender.sendMessage("/langmap remove <standName>");
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if (!this.hasAdminPermission(sender)) {
			return Collections.emptyList();
		}

		if (args.length == 1) {
			return this.complete(args[0], ROOT_SUBCOMMANDS);
		}

		if (args.length == 2) {
			if ("update".equalsIgnoreCase(args[0])) {
				List<String> players = new ArrayList<String>();
				for (Player player : Bukkit.getOnlinePlayers()) {
					players.add(player.getName());
				}
				return this.complete(args[1], players);
			}
			if ("cut".equalsIgnoreCase(args[0])) {
				List<String> combined = new ArrayList<String>(POSTER_TYPES);
				combined.addAll(SopPosters.getInstance().getPosterManager().getPosterIds());
				return this.complete(args[1], combined);
			}
			if ("get".equalsIgnoreCase(args[0])) {
				return this.complete(args[1], SopPosters.getInstance().getPosterManager().getPosterIds());
			}
			if ("remove".equalsIgnoreCase(args[0])) {
				ConfigurationSection section = SopPosters.getInstance().getConfigManager().getConfigs().getConfigurationSection("stands");
				List<String> stands = section == null ? Collections.emptyList() : new ArrayList<String>(section.getKeys(false));
				return this.complete(args[1], stands);
			}
		}

		if (args.length == 3 && "get".equalsIgnoreCase(args[0])) {
			ConfigurationSection section = SopPosters.getInstance().getConfigManager().getConfigs().getConfigurationSection("actions");
			List<String> actions = section == null ? Collections.emptyList() : new ArrayList<String>(section.getKeys(false));
			return this.complete(args[2], actions);
		}

		if (args.length == 3 && "cut".equalsIgnoreCase(args[0]) && POSTER_TYPES.contains(args[1].toLowerCase())) {
			return this.complete(args[2], Collections.emptyList());
		}

		return Collections.emptyList();
	}

	private boolean handleUpdate(CommandSender sender, String playerName) {
		Player player = Bukkit.getPlayer(playerName);
		if (player == null) {
			sender.sendMessage("Player is not online.");
			return true;
		}

		SopPosters.getInstance().getMapManager().updatePlayerMaps(player);
		sender.sendMessage("Maps updated for " + player.getName());
		return true;
	}

	private boolean handleCut(CommandSender sender, String[] args) {
		PosterType type = PosterType.LOCALIZED;
		String posterId;
		int frameIntervalTicks = 10;

		if (args.length >= 3 && POSTER_TYPES.contains(args[1].toLowerCase())) {
			type = PosterType.fromString(args[1]);
			posterId = args[2];
			if (type == PosterType.ANIMATED && args.length >= 4) {
				try {
					frameIntervalTicks = Math.max(1, Integer.parseInt(args[3]));
				} catch (NumberFormatException exception) {
					sender.sendMessage("frameIntervalTicks must be a number.");
					return true;
				}
			}
		} else {
			posterId = args[1];
		}

		try {
			PosterDefinition definition = SopPosters.getInstance().getPosterManager().cutPoster(type, posterId, frameIntervalTicks);
			sender.sendMessage(
				"Poster cut: " + definition.getId()
					+ " type=" + definition.getType().getConfigName()
					+ " (" + definition.getWidth() + "x" + definition.getHeight() + ")"
					+ ", frames=" + definition.getFrameCount()
					+ ", languages=" + definition.getLanguages()
					+ ", fallback=" + definition.getDefaultLanguage()
			);
		} catch (IOException exception) {
			sender.sendMessage("Cut failed: " + exception.getMessage());
		}
		return true;
	}

	private boolean handleGet(CommandSender sender, String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage("Only player can use /langmap get.");
			return true;
		}

		Player player = (Player) sender;
		String posterId = args[1];
		PosterDefinition poster = SopPosters.getInstance().getPosterManager().loadPoster(posterId);
		if (poster == null) {
			sender.sendMessage("Poster not found. Run /langmap cut " + posterId + " first.");
			return true;
		}

		String actionName = args.length >= 3 ? args[2] : null;

		player.getInventory().addItem(SopPosters.getInstance().getCreatorFrameService().createCreatorItem(poster, actionName));
		sender.sendMessage("Creator frame issued for poster " + posterId + ".");
		return true;
	}

	private boolean hasAdminPermission(CommandSender sender) {
		return sender.isOp() || sender.hasPermission("sopposters.admin") || sender.hasPermission("soplocalesimagesaddon.admin");
	}

	private List<String> complete(String token, List<String> source) {
		List<String> completions = new ArrayList<String>();
		StringUtil.copyPartialMatches(token, source, completions);
		Collections.sort(completions, String.CASE_INSENSITIVE_ORDER);
		return completions;
	}
}
