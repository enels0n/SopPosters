package net.enelson.sopposters.listeners;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.plugin.Plugin;
import org.bukkit.configuration.file.YamlConfiguration;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.EnumWrappers;
import com.comphenix.protocol.wrappers.WrappedEnumEntityUseAction;

import net.enelson.sopposters.SopPosters;
import net.enelson.sopposters.maps.LangPoster;
import net.enelson.sopposters.posters.PosterDefinition;

public class IFrameInteractHandler extends PacketAdapter {
	private List<String> cooldowns;
	private int COOLDOWN_TICKS = 30;

	public IFrameInteractHandler(Plugin plugin) {
		super(plugin, ListenerPriority.NORMAL, getPacketTypes());
		this.cooldowns = new ArrayList<>();
	}

	@Override
	public void onPacketReceiving(PacketEvent e) {
		try {
			PacketContainer packet = e.getPacket();
			int entityId = packet.getIntegers().read(0);
			WrappedEnumEntityUseAction wrappedAction = packet.getEnumEntityUseActions().read(0);
			EnumWrappers.EntityUseAction action = wrappedAction == null ? packet.getEntityUseActions().readSafely(0) : wrappedAction.getAction();

			if (this.hasCooldown(e.getPlayer().getName() + ":entityId:" + entityId))
				return;

			LangPoster poster = SopPosters.getInstance().getMapManager().getPosterByEntityID(entityId);
			if (poster == null) {
				return;
			}

			if (action == EnumWrappers.EntityUseAction.ATTACK) {
				this.handleAdminDestroy(e.getPlayer(), entityId);
				return;
			}

			if (poster.getAction() != null
					&& !this.hasCooldown(e.getPlayer().getName() + ":action:" + poster.getAction().getName())) {
				Bukkit.getScheduler().runTask(plugin, () -> {
					try {
						poster.runAction(e.getPlayer());
					} catch (Exception ignored) {
					}
				});

			}
		} catch (IllegalStateException ignored) {
		}
	}

	private static PacketType[] getPacketTypes() {
		PacketType[] packets;
		packets = new PacketType[] { PacketType.Play.Client.USE_ENTITY };
		return packets;
	}

	private boolean hasCooldown(String key) {
		if (this.cooldowns.contains(key))
			return true;
		this.cooldowns.add(key);
		Bukkit.getScheduler().runTaskLater(plugin, () -> this.cooldowns.remove(key), COOLDOWN_TICKS);
		return false;
	}

	private void handleAdminDestroy(org.bukkit.entity.Player player, int entityId) {
		if (!player.isSneaking()) {
			return;
		}
		if (!player.isOp() && !player.hasPermission("sopposters.admin") && !player.hasPermission("soplocalesimagesaddon.admin")) {
			return;
		}

		String standName = SopPosters.getInstance().getMapManager().getStandNameByEntityId(entityId);
		if (standName == null) {
			return;
		}

		Bukkit.getScheduler().runTask(plugin, () -> {
			if (player.getGameMode() != GameMode.CREATIVE) {
				YamlConfiguration config = SopPosters.getInstance().getConfigManager().getConfigs();
				String base = "stands." + standName;
				String posterId = config.getString(base + ".poster-id");
				String actionName = null;
				if (!config.getMapList(base + ".frames").isEmpty()) {
					Object rawAction = config.getMapList(base + ".frames").get(0).get("action");
					if (rawAction instanceof String) {
						actionName = (String) rawAction;
					}
				}
				if (posterId != null && !posterId.isEmpty()) {
					PosterDefinition poster = SopPosters.getInstance().getPosterManager().loadPoster(posterId);
					if (poster != null) {
						SopPosters.getInstance().getCreatorFrameService().giveCreatorItem(player, poster, actionName);
					}
				}
			}

			SopPosters.getInstance().getConfigManager().getConfigs().set("stands." + standName, null);
			SopPosters.getInstance().getConfigManager().saveConfigs();
			SopPosters.getInstance().getMapManager().removeStand(standName);
			player.sendMessage("Poster removed: " + standName);
		});
	}
}
