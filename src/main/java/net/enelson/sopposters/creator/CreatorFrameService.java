package net.enelson.sopposters.creator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import net.enelson.sopposters.SopPosters;
import net.enelson.sopposters.maps.MapManager;
import net.enelson.sopposters.posters.PosterDefinition;

public class CreatorFrameService {

	private final SopPosters plugin;
	private final NamespacedKey posterIdKey;
	private final NamespacedKey actionKey;
	private final NamespacedKey creatorKey;
	private final Map<UUID, PendingCreatorPlacement> pendingPlacements;

	public CreatorFrameService(SopPosters plugin) {
		this.plugin = plugin;
		this.posterIdKey = new NamespacedKey(plugin, "poster-id");
		this.actionKey = new NamespacedKey(plugin, "action");
		this.creatorKey = new NamespacedKey(plugin, "creator-frame");
		this.pendingPlacements = new HashMap<UUID, PendingCreatorPlacement>();
	}

	public ItemStack createCreatorItem(PosterDefinition poster, String actionName) {
		ItemStack item = new ItemStack(Material.ITEM_FRAME);
		ItemMeta meta = item.getItemMeta();
		if (meta == null) {
			return item;
		}

		meta.setDisplayName(ChatColor.AQUA + "Poster Creator: " + poster.getId());
		List<String> lore = new ArrayList<String>();
		lore.add(ChatColor.GRAY + "Poster: " + poster.getId());
		lore.add(ChatColor.GRAY + "Size: " + poster.getWidth() + "x" + poster.getHeight() + " maps");
		if (actionName != null && !actionName.isEmpty()) {
			lore.add(ChatColor.GRAY + "Action: " + actionName);
		}
		lore.add(ChatColor.YELLOW + "Place this frame as the top-left corner.");
		meta.setLore(lore);

		PersistentDataContainer pdc = meta.getPersistentDataContainer();
		pdc.set(this.creatorKey, PersistentDataType.BYTE, (byte) 1);
		pdc.set(this.posterIdKey, PersistentDataType.STRING, poster.getId());
		if (actionName != null && !actionName.isEmpty()) {
			pdc.set(this.actionKey, PersistentDataType.STRING, actionName);
		}

		item.setItemMeta(meta);
		return item;
	}

	public boolean isCreatorItem(ItemStack item) {
		if (item == null || item.getType() != Material.ITEM_FRAME || !item.hasItemMeta()) {
			return false;
		}
		ItemMeta meta = item.getItemMeta();
		return meta != null && meta.getPersistentDataContainer().has(this.creatorKey, PersistentDataType.BYTE);
	}

	public CreatorFrameData readItem(ItemStack item) {
		if (!this.isCreatorItem(item)) {
			return null;
		}

		PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
		String posterId = pdc.get(this.posterIdKey, PersistentDataType.STRING);
		String actionName = pdc.get(this.actionKey, PersistentDataType.STRING);
		if (posterId == null) {
			return null;
		}
		return new CreatorFrameData(posterId, actionName);
	}

	public void rememberPending(Player player, CreatorFrameData data, EquipmentSlot hand) {
		this.pendingPlacements.put(player.getUniqueId(), new PendingCreatorPlacement(data, hand));
	}

	public PendingCreatorPlacement consumePending(Player player) {
		return this.pendingPlacements.remove(player.getUniqueId());
	}

	public void clearPending(Player player) {
		this.pendingPlacements.remove(player.getUniqueId());
	}

	public void consumeOneFrame(Player player, EquipmentSlot hand) {
		if (player.getGameMode() == GameMode.CREATIVE) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		ItemStack item = hand == EquipmentSlot.OFF_HAND ? inventory.getItemInOffHand() : inventory.getItemInMainHand();
		if (item == null || item.getType() == Material.AIR) {
			return;
		}

		if (item.getAmount() <= 1) {
			if (hand == EquipmentSlot.OFF_HAND) {
				inventory.setItemInOffHand(null);
			} else {
				inventory.setItemInMainHand(null);
			}
			return;
		}

		item.setAmount(item.getAmount() - 1);
		if (hand == EquipmentSlot.OFF_HAND) {
			inventory.setItemInOffHand(item);
		} else {
			inventory.setItemInMainHand(item);
		}
	}

	public void giveCreatorItem(Player player, PosterDefinition poster, String actionName) {
		ItemStack item = this.createCreatorItem(poster, actionName);
		Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
		for (ItemStack leftover : leftovers.values()) {
			player.getWorld().dropItemNaturally(player.getLocation(), leftover);
		}
	}

	public boolean hasBlockingFrames(ItemFrame placedFrame, List<Map<String, Object>> frameMaps) {
		MapManager mapManager = this.plugin.getMapManager();
		for (Map<String, Object> frame : frameMaps) {
			int x = ((Integer) frame.get("x")).intValue();
			int y = ((Integer) frame.get("y")).intValue();
			int z = ((Integer) frame.get("z")).intValue();

			if (mapManager.hasVirtualFrameAt(placedFrame.getWorld(), x, y, z)) {
				return true;
			}

			Location location = new Location(placedFrame.getWorld(), x + 0.5D, y + 0.5D, z + 0.5D);
			for (Entity entity : placedFrame.getWorld().getNearbyEntities(location, 0.35D, 0.35D, 0.35D)) {
				if (!(entity instanceof Hanging)) {
					continue;
				}
				if (entity.getUniqueId().equals(placedFrame.getUniqueId())) {
					continue;
				}
				return true;
			}
		}

		return false;
	}

	public List<Map<String, Object>> createFrameLayout(ItemFrame frame, PosterDefinition poster, String actionName, Player player) {
		List<Map<String, Object>> frames = new ArrayList<Map<String, Object>>();
		BlockFace facing = frame.getFacing();
		BlockFace playerFacing = this.resolveHorizontalFacing(player);
		int anchorX = frame.getLocation().getBlockX();
		int anchorY = frame.getLocation().getBlockY();
		int anchorZ = frame.getLocation().getBlockZ();
		double anchorPx = frame.getLocation().getX();
		double anchorPy = frame.getLocation().getY();
		double anchorPz = frame.getLocation().getZ();
		int index = 1;

		for (int row = 0; row < poster.getHeight(); row++) {
			for (int column = 0; column < poster.getWidth(); column++) {
				int x = anchorX;
				int y = anchorY;
				int z = anchorZ;
				double px = anchorPx;
				double py = anchorPy;
				double pz = anchorPz;

				switch (facing) {
					case NORTH:
					case SOUTH:
					case EAST:
					case WEST:
						if (playerFacing == BlockFace.NORTH) {
							x = anchorX + column;
							px = anchorPx + column;
						} else if (playerFacing == BlockFace.SOUTH) {
							x = anchorX - column;
							px = anchorPx - column;
						} else if (playerFacing == BlockFace.EAST) {
							z = anchorZ + column;
							pz = anchorPz + column;
						} else {
							z = anchorZ - column;
							pz = anchorPz - column;
						}
						y = anchorY - row;
						py = anchorPy - row;
						break;
					case UP:
					case DOWN:
						if (playerFacing == BlockFace.NORTH) {
							x = anchorX + column;
							z = anchorZ + row;
							px = anchorPx + column;
							pz = anchorPz + row;
						} else if (playerFacing == BlockFace.SOUTH) {
							x = anchorX - column;
							z = anchorZ - row;
							px = anchorPx - column;
							pz = anchorPz - row;
						} else if (playerFacing == BlockFace.EAST) {
							x = anchorX - row;
							z = anchorZ + column;
							px = anchorPx - row;
							pz = anchorPz + column;
						} else {
							x = anchorX + row;
							z = anchorZ - column;
							px = anchorPx + row;
							pz = anchorPz - column;
						}
						break;
					default:
						break;
				}

				Map<String, Object> frameData = new HashMap<String, Object>();
				frameData.put("x", Integer.valueOf(x));
				frameData.put("y", Integer.valueOf(y));
				frameData.put("z", Integer.valueOf(z));
				frameData.put("px", Double.valueOf(px));
				frameData.put("py", Double.valueOf(py));
				frameData.put("pz", Double.valueOf(pz));
				frameData.put("index", Integer.valueOf(index));
				if (actionName != null && !actionName.isEmpty()) {
					frameData.put("action", actionName);
				}
				frames.add(frameData);
				index++;
			}
		}

		return frames;
	}

	public int resolvePlacementRotation(ItemFrame frame, Player player, int baseRotation) {
		int normalized = ((baseRotation % 360) + 360) % 360;
		BlockFace facing = frame.getFacing();
		if (facing != BlockFace.UP && facing != BlockFace.DOWN) {
			return normalized;
		}

		BlockFace playerFacing = this.resolveHorizontalFacing(player);
		int offset = 0;
		if (playerFacing == BlockFace.WEST) {
			offset = 90;
		} else if (playerFacing == BlockFace.NORTH) {
			offset = 180;
		} else if (playerFacing == BlockFace.EAST) {
			offset = 270;
		}

		if (facing == BlockFace.UP || facing == BlockFace.DOWN) {
			offset = (offset + 180) % 360;
		}

		return ((normalized + offset) % 360 + 360) % 360;
	}

	private BlockFace resolveHorizontalFacing(Player player) {
		if (player == null) {
			return BlockFace.NORTH;
		}

		float yaw = player.getLocation().getYaw();
		yaw = (yaw % 360.0F + 360.0F) % 360.0F;
		if (yaw >= 45.0F && yaw < 135.0F) {
			return BlockFace.WEST;
		}
		if (yaw >= 135.0F && yaw < 225.0F) {
			return BlockFace.NORTH;
		}
		if (yaw >= 225.0F && yaw < 315.0F) {
			return BlockFace.EAST;
		}
		return BlockFace.SOUTH;
	}

	public String createStandId(String posterId, ItemFrame frame) {
		String world = frame.getWorld().getName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_");
		return posterId + "_" + world + "_" + frame.getLocation().getBlockX() + "_" + frame.getLocation().getBlockY() + "_" + frame.getLocation().getBlockZ();
	}
}
