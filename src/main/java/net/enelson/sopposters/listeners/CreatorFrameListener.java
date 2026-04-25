package net.enelson.sopposters.listeners;

import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import net.enelson.sopposters.SopPosters;
import net.enelson.sopposters.creator.CreatorFrameData;
import net.enelson.sopposters.creator.CreatorFrameService;
import net.enelson.sopposters.creator.PendingCreatorPlacement;
import net.enelson.sopposters.posters.PosterDefinition;

public class CreatorFrameListener implements Listener {

	@EventHandler
	public void onInteract(PlayerInteractEvent event) {
		if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getItem() == null) {
			return;
		}

		CreatorFrameService service = SopPosters.getInstance().getCreatorFrameService();
		ItemStack item = event.getItem();
		if (!service.isCreatorItem(item)) {
			return;
		}

		EquipmentSlot hand = event.getHand() == null ? EquipmentSlot.HAND : event.getHand();
		CreatorFrameData data = service.readItem(item);
		if (data != null) {
			service.rememberPending(event.getPlayer(), data, hand);
		}
	}

	@EventHandler
	public void onHangingPlace(HangingPlaceEvent event) {
		if (!(event.getEntity() instanceof ItemFrame)) {
			return;
		}

		Player player = event.getPlayer();
		if (player == null) {
			return;
		}

		CreatorFrameService service = SopPosters.getInstance().getCreatorFrameService();
		PendingCreatorPlacement pending = service.consumePending(player);
		if (pending == null) {
			return;
		}

		CreatorFrameData data = pending.getData();
		PosterDefinition poster = SopPosters.getInstance().getPosterManager().loadPoster(data.getPosterId());
		if (poster == null) {
			player.sendMessage("Poster not found: " + data.getPosterId());
			return;
		}

		ItemFrame frame = (ItemFrame) event.getEntity();
		List<Map<String, Object>> frames = service.createFrameLayout(frame, poster, data.getActionName(), player);
		if (service.hasBlockingFrames(frame, frames)) {
			player.sendMessage("There are other frames or posters in the target area.");
			return;
		}

		event.setCancelled(true);

		String standId = service.createStandId(poster.getId(), frame);
		int effectiveRotation = service.resolvePlacementRotation(frame, player, 0);
		player.sendMessage("Preparing poster: " + standId + "...");
		Bukkit.getScheduler().runTaskAsynchronously(SopPosters.getInstance(), () -> {
			try {
				SopPosters.getInstance().getPosterManager().warmupPosterCaches(poster);
			} catch (Exception exception) {
				Bukkit.getScheduler().runTask(SopPosters.getInstance(), () ->
					player.sendMessage("Failed to prepare poster: " + exception.getMessage())
				);
				return;
			}

			Bukkit.getScheduler().runTask(SopPosters.getInstance(), () -> {
				if (!player.isOnline()) {
					return;
				}
				YamlConfiguration config = SopPosters.getInstance().getConfigManager().getConfigs();
				String base = "stands." + standId;
				config.set(base + ".world", frame.getWorld().getName());
				config.set(base + ".direction", frame.getFacing().name());
				config.set(base + ".rotation", Integer.valueOf(effectiveRotation));
				config.set(base + ".poster-id", poster.getId());
				config.set(base + ".frames", frames);
				SopPosters.getInstance().getConfigManager().saveConfigs();
				SopPosters.getInstance().getMapManager().addOrReplaceStand(standId);
				service.consumeOneFrame(player, pending.getHand());
				player.sendMessage("Poster created: " + standId);
			});
		});
	}
}
