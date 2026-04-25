package net.enelson.sopposters.maps;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.reflect.StructureModifier;
import com.comphenix.protocol.utility.MinecraftReflection;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import com.google.common.collect.Lists;
import me.clip.placeholderapi.PlaceholderAPI;
import net.enelson.sopposters.SopPosters;
import net.enelson.sopposters.posters.PosterDefinition;
import net.enelson.sopposters.posters.PosterType;
import net.enelson.sopposters.utils.Utils;
import net.enelson.sopposters.version.MapPacketAdapter;
import net.enelson.sopposters.version.MapPacketAdapter_1_16_5;
import net.enelson.sopposters.version.MapPacketAdapter_1_21_1;
import net.enelson.sopposters.version.MapPacketAdapter_1_21_11;

public class MapManager {

	private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+\\.\\d+(?:\\.\\d+)?)");

	private String placeholder;
	private String defaultLang;
	private List<LangStand> stands;
	private List<Action> actions;
	private final MapPacketAdapter mapPacketAdapter;
	private final Map<UUID, String> playerLanguages;

	public MapManager(SopPosters plugin) {
		this.placeholder = plugin.getConfigManager().getConfigs().getString("language-placeholder",
			plugin.getConfigManager().getConfigs().getString("placeholder", "%alocales_main_language-name-abbreviated%"));
		this.defaultLang = plugin.getConfigManager().getConfigs().getString("default-language");
		String normalizedVersion = normalizeVersion(Bukkit.getBukkitVersion());
		this.mapPacketAdapter = resolveMapPacketAdapter(normalizedVersion);
		this.playerLanguages = new ConcurrentHashMap<UUID, String>();

		if (this.mapPacketAdapter == null) {
			throw new IllegalStateException("No map packet adapter for " + normalizedVersion);
		}

		this.stands = new ArrayList<LangStand>();
		this.actions = new ArrayList<Action>();

		YamlConfiguration cfg = plugin.getConfigManager().getConfigs();

		for (String actionName : cfg.getConfigurationSection("actions").getKeys(false)) {
			this.actions.add(new Action(actionName, cfg.getStringList("actions." + actionName)));
		}

		int entityId = 20000502;
		if (cfg.getConfigurationSection("stands") == null) {
			return;
		}
		for (String standId : cfg.getConfigurationSection("stands").getKeys(false)) {
			LangStand stand = this.loadStand(standId, cfg, ++entityId);
			if (stand != null) {
				this.stands.add(stand);
				entityId += stand.getAllEntityIds().size() - 1;
			}
		}

		Bukkit.getOnlinePlayers().forEach(p -> this.updatePlayerMaps(p));
	}

	private LangStand loadStand(String standId, YamlConfiguration cfg, int baseEntityId) {
		String base = "stands." + standId;
		String worldName = cfg.getString(base + ".world");
		World world = Bukkit.getWorld(worldName);
		if (world == null) {
			SopPosters.getInstance().getLogger().warning("Unknow world: " + worldName);
			return null;
		}

		int direction = Utils.getDirection(cfg.getString(base + ".direction"));
		List<Map<?, ?>> postersMap = cfg.getMapList(base + ".frames");
		int rotation = Utils.normalizeRotation(cfg.getInt(base + ".rotation", 0));
		List<LangPoster> posters = new ArrayList<LangPoster>();
		PosterDefinition posterDefinition = null;
		String posterId = cfg.getString(base + ".poster-id");
		if (posterId != null && !posterId.isEmpty()) {
			posterDefinition = SopPosters.getInstance().getPosterManager().loadPoster(posterId);
		}

		int entityId = baseEntityId;
		for (int i = 0; i < postersMap.size(); i++) {
			List<LangMap> maps = new ArrayList<LangMap>();
			if (posterDefinition != null) {
				int tileIndex = i + 1;
				if (posterDefinition.getType() == PosterType.LOCALIZED) {
					for (String language : posterDefinition.getLanguages()) {
						maps.add(new LangMap(language, this.allocateMapId(world), SopPosters.getInstance().getPosterManager().getTilePath(posterId, language, tileIndex), rotation));
					}
				} else if (posterDefinition.getType() == PosterType.STATIC) {
					maps.add(new LangMap("static", this.allocateMapId(world), SopPosters.getInstance().getPosterManager().getStaticTilePath(posterId, tileIndex), rotation));
				} else if (posterDefinition.getType() == PosterType.ANIMATED) {
					maps.add(LangMap.animated(
						"animated",
						this.allocateMapId(world),
						SopPosters.getInstance().getPosterManager().getAnimatedTilePaths(posterId, posterDefinition.getFrameCount(), tileIndex),
						rotation,
						posterDefinition.getFrameIntervalTicks()
					));
				}
			} else if (cfg.getConfigurationSection(base + ".maps") != null) {
				for (String language : cfg.getConfigurationSection(base + ".maps").getKeys(false)) {
					maps.add(new LangMap(language, this.allocateMapId(world), cfg.getStringList(base + ".maps." + language).get(i), rotation));
				}
			}
			Location location = Utils.getLocation(worldName, postersMap.get(i));
			Action action = null;
			if (postersMap.get(i).containsKey("action")) {
				String actionName = (String) postersMap.get(i).get("action");
				action = this.actions.stream().filter(a -> a.getName().equals(actionName)).findFirst().orElse(null);
			}
			posters.add(new LangPoster(location, maps, entityId++, action));
		}

		return new LangStand(standId, world, posters, direction);
	}

	private MapPacketAdapter resolveMapPacketAdapter(String version) {
		if ("1.16.5".equals(version)) {
			return new MapPacketAdapter_1_16_5();
		}
		if ("1.21.11".equals(version)) {
			return new MapPacketAdapter_1_21_11();
		}
		if ("1.21.1".equals(version)) {
			return new MapPacketAdapter_1_21_1();
		}
		if (version.startsWith("1.21.")) {
			return new MapPacketAdapter_1_21_11();
		}
		return null;
	}

	private String normalizeVersion(String version) {
		if (version == null || version.isEmpty()) {
			return "";
		}
		Matcher matcher = VERSION_PATTERN.matcher(version);
		if (matcher.find()) {
			return matcher.group(1);
		}
		return version;
	}

	private int allocateMapId(World world) {
		return Bukkit.createMap(world).getId();
	}

	public void updatePlayerMaps(Player player) {
		this.clearPlayerMap(player);
		String lang = this.resolveLanguage(player);
		this.playerLanguages.put(player.getUniqueId(), lang);
		if (SopPosters.getInstance().isMapUpdateDebugEnabled()) {
			SopPosters.getInstance().getLogger().info("[debug] update maps for " + player.getName() + " lang=" + lang + " world=" + player.getWorld().getName());
		}
		World world = player.getWorld();
		this.stands.stream().filter(s -> s.getWorld().equals(world)).forEach(s -> this.spawnStandForPlayer(player, s, lang));
	}

	public boolean updatePlayerMapsIfLanguageChanged(Player player) {
		String currentLanguage = this.resolveLanguage(player);
		String previousLanguage = this.playerLanguages.get(player.getUniqueId());
		if (currentLanguage.equals(previousLanguage)) {
			return false;
		}
		this.updatePlayerMaps(player);
		return true;
	}

	public void clearPlayerState(Player player) {
		if (player == null) {
			return;
		}
		this.playerLanguages.remove(player.getUniqueId());
		this.clearPlayerMap(player);
	}

	private String resolveLanguage(Player player) {
		String lang = PlaceholderAPI.setPlaceholders(player, placeholder);
		if (lang == null || lang.trim().isEmpty()) {
			return this.defaultLang;
		}
		return lang.toLowerCase();
	}

	private void spawnStandForPlayer(Player player, LangStand stand, String language) {
		int direction = stand.getDirection();
		for (HashMap<String, Object> data : stand.getDatas(language, this.defaultLang)) {
			Location location = (Location) data.get("location");
			int entityId = (int) data.get("entityId");
			UUID uuid = (UUID) data.get("uuid");
			LangMap map = (LangMap) data.get("map");
			this.spawnVirtualItemFrame(player, location, direction, map.getMapId(), entityId, uuid, map.getColors(0L));
		}
	}

	public void tickAnimations(long tick) {
		if (!this.hasAnimatedPosters()) {
			return;
		}

		for (Player player : Bukkit.getOnlinePlayers()) {
			World world = player.getWorld();
			String language = this.playerLanguages.computeIfAbsent(player.getUniqueId(), uuid -> this.resolveLanguage(player));
			for (LangStand stand : this.stands) {
				if (!stand.getWorld().equals(world)) {
					continue;
				}
				for (LangPoster poster : stand.getPosters()) {
					LangMap map = poster.getMap(language);
					if (map == null) {
						map = poster.getMap(this.defaultLang);
					}
					if (map == null || !map.isAnimated()) {
						continue;
					}
					try {
						PacketContainer mapPacket = this.createMapPacket(map.getMapId(), map.getColors(tick));
						SopPosters.getInstance().getProtocolManager().sendServerPacket(player, mapPacket);
					} catch (Exception exception) {
						exception.printStackTrace();
					}
				}
			}
		}
	}

	@SuppressWarnings({ "deprecation", "removal" })
	private void spawnVirtualItemFrame(Player player, Location loc, int direction, int mapId, int entityId, UUID uuid, byte[] colors) {
		try {
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] spawn frame player=" + player.getName()
						+ " entityId=" + entityId
						+ " mapId=" + mapId
						+ " dir=" + direction
						+ " loc=" + loc.getWorld().getName() + " "
						+ loc.getX() + "," + loc.getY() + "," + loc.getZ()
						+ " colors=" + colors.length
				);
			}
			PacketContainer spawn = SopPosters.getInstance().getProtocolManager().createPacket(PacketType.Play.Server.SPAWN_ENTITY);
			spawn.getIntegers().write(0, entityId);
			spawn.getUUIDs().write(0, uuid);
			spawn.getEntityTypeModifier().write(0, org.bukkit.entity.EntityType.ITEM_FRAME);
			spawn.getDoubles().write(0, loc.getX());
			spawn.getDoubles().write(1, loc.getY());
			spawn.getDoubles().write(2, loc.getZ());
			spawn.getIntegers().write(1, direction);
			SopPosters.getInstance().getProtocolManager().sendServerPacket(player, spawn);

			ItemStack item = new ItemStack(Material.FILLED_MAP);
			MapMeta itemMeta = (MapMeta) item.getItemMeta();
			itemMeta.setMapId(mapId);
			item.setItemMeta(itemMeta);

			Object nmsStack = MinecraftReflection.getMinecraftItemStack(item);

			PacketContainer meta = SopPosters.getInstance().getProtocolManager().createPacket(PacketType.Play.Server.ENTITY_METADATA);
			meta.getIntegers().write(0, entityId);
			StructureModifier<List<WrappedDataValue>> watchableAccessor = meta.getDataValueCollectionModifier();
			List<WrappedDataValue> values = Lists.newArrayList();
			values.add(new WrappedDataValue(9, WrappedDataWatcher.Registry.getItemStackSerializer(false), nmsStack));
			values.add(new WrappedDataValue(
				0,
				WrappedDataWatcher.Registry.get(Byte.class),
				(byte) 32
			));
			watchableAccessor.write(0, values);
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] meta packet class=" + meta.getHandle().getClass().getName()
				);
				SopPosters.getInstance().getLogger().info("[debug] nms stack=" + String.valueOf(nmsStack));
				for (int i = 0; i < values.size(); i++) {
					SopPosters.getInstance().getLogger().info("[debug] packed[" + i + "]=" + String.valueOf(values.get(i)));
				}
			}
			SopPosters.getInstance().getProtocolManager().sendServerPacket(player, meta);

			PacketContainer mapPacket = this.createMapPacket(mapId, colors);
			if (SopPosters.getInstance().isPacketDebugEnabled()) {
				SopPosters.getInstance().getLogger().info(
					"[debug] map packet class=" + mapPacket.getHandle().getClass().getName()
				);
			}
			SopPosters.getInstance().getProtocolManager().sendServerPacket(player, mapPacket);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private PacketContainer createMapPacket(int mapId, byte[] colors) throws Exception {
		PacketContainer mapPacket = SopPosters.getInstance().getProtocolManager().createPacket(PacketType.Play.Server.MAP);
		Object mapIdObject = this.createMapId(mapId);
		mapPacket.getModifier().write(0, mapIdObject);
		mapPacket.getBytes().write(0, Byte.valueOf((byte) 3));
		mapPacket.getBooleans().write(0, Boolean.FALSE);
		mapPacket.getModifier().write(3, Optional.of(Collections.emptyList()));
		Object mapPatch = this.createMapPatch(colors);
		mapPacket.getModifier().write(4, Optional.of(mapPatch));
		if (SopPosters.getInstance().isPacketDebugEnabled()) {
			SopPosters.getInstance().getLogger().info(
				"[debug] create map packet mapId=" + mapId + " packet=" + mapPacket.getHandle().getClass().getName()
			);
		}
		return mapPacket;
	}

	private Object createMapId(int mapId) throws Exception {
		Class<?> mapIdClass = Class.forName("net.minecraft.world.level.saveddata.maps.MapId");
		Constructor<?> constructor = mapIdClass.getDeclaredConstructor(int.class);
		constructor.setAccessible(true);
		return constructor.newInstance(Integer.valueOf(mapId));
	}

	private Object createMapPatch(byte[] colors) throws Exception {
		Class<?> patchClass = Class.forName("net.minecraft.world.level.saveddata.maps.MapItemSavedData$MapPatch");
		Constructor<?> constructor = patchClass.getDeclaredConstructor(int.class, int.class, int.class, int.class, byte[].class);
		constructor.setAccessible(true);
		return constructor.newInstance(
			Integer.valueOf(0),
			Integer.valueOf(0),
			Integer.valueOf(128),
			Integer.valueOf(128),
			colors
		);
	}

	private void clearPlayerMap(Player player) {
		for (LangStand s : this.stands) {
			this.destroyStandForPlayer(player, s);
		}

	}

	private void destroyStandForPlayer(Player player, LangStand stand) {
		stand.getAllEntityIds().forEach(id -> {
			try {
				PacketContainer destroy = SopPosters.getInstance().getProtocolManager().createPacket(PacketType.Play.Server.ENTITY_DESTROY);
				destroy.getIntLists().write(0, Collections.singletonList(id));
				SopPosters.getInstance().getProtocolManager().sendServerPacket(player, destroy);
			} catch (Exception ignored) {
			}
		});
	}

	public LangPoster getPosterByEntityID(int entityId) {
		LangPoster poster = null;
		for (LangStand s : this.stands) {
			poster = s.getPosterByEntityId(entityId);
			if (poster != null) {
				return poster;
			}
		}
		return poster;
	}

	public String getStandNameByEntityId(int entityId) {
		for (LangStand stand : this.stands) {
			if (stand.getPosterByEntityId(entityId) != null) {
				return stand.getStandName();
			}
		}
		return null;
	}

	public boolean addOrReplaceStand(String standId) {
		LangStand existing = this.getStandByName(standId);
		if (existing != null) {
			this.removeStandInternal(existing);
		}

		YamlConfiguration cfg = SopPosters.getInstance().getConfigManager().getConfigs();
		LangStand stand = this.loadStand(standId, cfg, 20000502 + this.countPosters());
		if (stand == null) {
			return false;
		}

		this.stands.add(stand);
		for (Player player : Bukkit.getOnlinePlayers()) {
			if (!player.getWorld().equals(stand.getWorld())) {
				continue;
			}
			String language = this.playerLanguages.computeIfAbsent(player.getUniqueId(), uuid -> this.resolveLanguage(player));
			this.spawnStandForPlayer(player, stand, language);
		}
		return true;
	}

	public boolean removeStand(String standId) {
		LangStand stand = this.getStandByName(standId);
		if (stand == null) {
			return false;
		}
		this.removeStandInternal(stand);
		return true;
	}

	private void removeStandInternal(LangStand stand) {
		this.stands.remove(stand);
		for (Player player : Bukkit.getOnlinePlayers()) {
			if (!player.getWorld().equals(stand.getWorld())) {
				continue;
			}
			this.destroyStandForPlayer(player, stand);
		}
	}

	private LangStand getStandByName(String standId) {
		for (LangStand stand : this.stands) {
			if (stand.getStandName().equals(standId)) {
				return stand;
			}
		}
		return null;
	}

	private int countPosters() {
		int count = 0;
		for (LangStand stand : this.stands) {
			count += stand.getAllEntityIds().size();
		}
		return count;
	}

	public void deInit() {
		this.playerLanguages.clear();
		for (Player player : Bukkit.getOnlinePlayers()) {
			this.clearPlayerMap(player);
		}
	}

	public boolean hasVirtualFrameAt(World world, int x, int y, int z) {
		for (LangStand stand : this.stands) {
			if (!stand.getWorld().equals(world)) {
				continue;
			}
			if (stand.hasPosterAt(x, y, z)) {
				return true;
			}
		}
		return false;
	}

	public boolean hasAnimatedPosters() {
		for (LangStand stand : this.stands) {
			for (LangPoster poster : stand.getPosters()) {
				if (poster.isAnimated()) {
					return true;
				}
			}
		}
		return false;
	}
}
