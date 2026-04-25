package net.enelson.sopposters.maps;

import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public class LangPoster {
	
	private Location location;
	private List<LangMap> maps;
	private int entityId;
	private UUID uuid;
	private Action action;
	
	LangPoster(Location location, List<LangMap> maps, int entityId, Action action) {
		this.location = location;
		this.maps = maps;
		this.entityId = (int) (entityId+System.currentTimeMillis());
		this.uuid = UUID.randomUUID();
		this.action = action;
	}
	
	public LangMap getMap(String language) {
		LangMap exact = this.maps.stream().filter(m -> m.getLanguage().equals(language)).findFirst().orElse(null);
		if (exact != null) {
			return exact;
		}
		return this.maps.isEmpty() ? null : this.maps.get(0);
	}
	
	public String runAction(Player player) {
		if(this.action != null) {
			this.action.execute(player);
			return this.action.getName();
		}
		return null;
	}

	public Location getLocation() {
		return this.location;
	}

	public int getEntityId() {
		return this.entityId;
	}

	public UUID getUuid() {
		return this.uuid;
	}

	public Action getAction() {
		return this.action;
	}

	public boolean isAt(int x, int y, int z) {
		return this.location.getBlockX() == x && this.location.getBlockY() == y && this.location.getBlockZ() == z;
	}

	public boolean isAnimated() {
		LangMap map = this.maps.isEmpty() ? null : this.maps.get(0);
		return map != null && map.isAnimated();
	}
}

