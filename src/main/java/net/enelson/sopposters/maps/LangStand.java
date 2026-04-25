package net.enelson.sopposters.maps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import org.bukkit.World;

public class LangStand {
	
	private String standName;
	private World world;
	private List<LangPoster> posters;
	private int direction;
	
	LangStand(String standName, World world, List<LangPoster> posters, int direction) {
		this.standName = standName;
		this.world = world;
		this.posters = posters;
		this.direction = direction;
	}
	
	public List<HashMap<String, Object>> getDatas(String language, String defaultLanguage) {
		List<HashMap<String, Object>> datas = new ArrayList<>();
		
		for(LangPoster poster : this.posters) {
			HashMap<String, Object> data = new HashMap<>();
			data.put("location", poster.getLocation());
			data.put("entityId", poster.getEntityId());
			data.put("uuid", poster.getUuid());
			LangMap map = poster.getMap(language);
			if(map == null)
				map = poster.getMap(defaultLanguage);
			data.put("map", map);
			datas.add(data);
		}
		return datas;
	}
	
	public List<Integer> getAllEntityIds() {
		List<Integer> ids = new ArrayList<>();
		this.posters.forEach(p -> ids.add(p.getEntityId()));
		return ids;
	}
	
	public List<UUID> getAllEntityUuids() {
		List<UUID> ids = new ArrayList<>();
		this.posters.forEach(p -> ids.add(p.getUuid()));
		return ids;
	}
	
	public LangPoster getPosterByEntityId(int entityId) {
		return this.posters.stream().filter(p -> p.getEntityId() == entityId).findFirst().orElse(null);
	}

	public boolean hasPosterAt(int x, int y, int z) {
		return this.posters.stream().anyMatch(p -> p.isAt(x, y, z));
	}

	public List<LangPoster> getPosters() {
		return this.posters;
	}

	public String getStandName() {
		return this.standName;
	}

	public World getWorld() {
		return this.world;
	}

	public int getDirection() {
		return this.direction;
	}
}

