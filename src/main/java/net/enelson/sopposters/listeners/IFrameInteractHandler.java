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
			EnumWrappers.EntityUseAction action = packet.getEntityUseActions().readSafely(0);
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] use-entity player=" + e.getPlayer().getName()
						+ " entityId=" + entityId
						+ " action=" + String.valueOf(action)
						+ " sneaking=" + e.getPlayer().isSneaking()
						+ " adminIntent=" + this.isAdminRemovalIntent(e.getPlayer())
				);
			}
			if (this.hasCooldown(e.getPlayer().getName() + ":entityId:" + entityId))
				return;

			LangPoster poster = SopPosters.getInstance().getMapManager().getPosterByEntityID(entityId);
			if (poster == null) {
				if (SopPosters.getInstance().isPacketDebugEnabled()) {
					SopPosters.getInstance().getLogger().info(
						"[debug] use-entity no poster for entityId=" + entityId
					);
				}
				return;
			}
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] use-entity matched poster entityId=" + entityId
						+ " stand=" + SopPosters.getInstance().getMapManager().getStandNameByEntityId(entityId)
				);
			}

			if (this.isAdminRemovalIntent(e.getPlayer())) {
				if (SopPosters.getInstance().isPacketDebugEnabled()) {
					SopPosters.getInstance().getLogger().info(
						"[debug] use-entity entering admin remove path entityId=" + entityId
					);
				}
				this.handleAdminDestroy(e.getPlayer(), entityId);
				return;
			}

			if (action == EnumWrappers.EntityUseAction.ATTACK) {
				if (SopPosters.getInstance().isPacketDebugEnabled()) {
					SopPosters.getInstance().getLogger().info(
						"[debug] use-entity entering attack remove path entityId=" + entityId
					);
				}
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
		if (!this.isAdminRemovalIntent(player)) {
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] remove denied entityId=" + entityId + " player=" + player.getName()
				);
			}
			return;
		}

		String standName = SopPosters.getInstance().getMapManager().getStandNameByEntityId(entityId);
		if (standName == null) {
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] remove no stand for entityId=" + entityId
				);
			}
			return;
		}
		if (SopPosters.getInstance().isPacketDebugEnabled()) {
			SopPosters.getInstance().getLogger().info(
				"[debug] remove stand=" + standName + " entityId=" + entityId
			);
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
						if (SopPosters.getInstance().isPacketDebugEnabled()) {
							SopPosters.getInstance().getLogger().info(
								"[debug] remove returned creator item stand=" + standName
									+ " posterId=" + posterId
									+ " action=" + String.valueOf(actionName)
									+ " player=" + player.getName()
							);
						}
					}
				}
			} else if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] remove no item return because player is in CREATIVE player=" + player.getName()
				);
			}

			SopPosters.getInstance().getConfigManager().getConfigs().set("stands." + standName, null);
			SopPosters.getInstance().getConfigManager().saveConfigs();
			SopPosters.getInstance().getMapManager().removeStand(standName);
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] remove completed stand=" + standName + " entityId=" + entityId
				);
			}
			player.sendMessage("Poster removed: " + standName);
		});
	}

	private boolean isAdminRemovalIntent(org.bukkit.entity.Player player) {
		if (!player.isSneaking()) {
			return false;
		}
		return player.isOp() || player.hasPermission("sopposters.admin");
	}
}
