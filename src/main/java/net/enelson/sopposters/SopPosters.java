package net.enelson.sopposters;

import net.enelson.sopposters.commands.MainCommand;
import net.enelson.sopposters.configs.ConfigManager;
import net.enelson.sopposters.creator.CreatorFrameService;
import net.enelson.sopposters.listeners.IFrameInteractHandler;
import net.enelson.sopposters.maps.MapManager;
import net.enelson.sopposters.posters.PosterManager;
import net.enelson.sopposters.utils.Message;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.google.common.reflect.ClassPath;
import com.sk89q.worldedit.bukkit.WorldEditPlugin;

public class SopPosters extends JavaPlugin implements Listener {

	private static SopPosters plugin;
	private ConfigManager configManager;
	private ProtocolManager protocolManager;
	private MapManager mapManager;
	private PosterManager posterManager;
	private CreatorFrameService creatorFrameService;
	private BukkitTask languageRefreshTask;
	private BukkitTask animationTask;
	private long animationTick;
	private int[] mapColors = {
		    // ID 0 вЂ” NONE (transparent)
		    0x000000, 0x000000, 0x000000, 0x000000,
		    // ID 1 вЂ” GRASS (127,178,56)
		    0x447136, 0x577F30, 0x6F9838, 0x7FB238,
		    // ID 2 вЂ” SAND (247,233,163)
		    0x83824A, 0xB4904B, 0xD7AC4A, 0xF7E9A3,
		    // ID 3 вЂ” WOOL (199,199,199)
		    0xA080A0, 0xC3C399, 0xDACCC7, 0xC7C7C7,
		    // ID 4 вЂ” FIRE (255,0,0)
		    0x870000, 0xB40000, 0xDC0000, 0xFF0000,
		    // ID 5 вЂ” ICE (160,160,255)
		    0x6F6F97, 0xB4B4BB, 0xDCDCEC, 0xA0A0FF,
		    // ID 6 вЂ” METAL (167,167,167)
		    0x8D8D8D, 0xBACAC5, 0xE3E3E3, 0xA7A7A7,
		    // ID 7 вЂ” PLANT (0,124,0)
		    0x005A00, 0x008C00, 0x009E00, 0x007C00,
		    // ID 8 вЂ” SNOW (255,255,255)
		    0x8F8F8F, 0xB4B4B4, 0xDCDCDC, 0xFFFFFF,
		    // ID 9 вЂ” CLAY (164,168,184)
		    0x6F7472, 0xB4B7BD, 0xDCDDD4, 0xA4A8B8,
		    // ID 10 вЂ” DIRT (151,109,77)
		    0x5D4A33, 0xB48A3A, 0xDCD3B3, 0x976D4D,
		    // ID 11 вЂ” STONE (112,112,112)
		    0x3B3B3B, 0x808080, 0xB0B0B0, 0x707070,
		    // ID 12 вЂ” WATER (64,64,255)
		    0x23187F, 0xB44040, 0xDCDCAA, 0x4040FF,
		    // ID 13 вЂ” WOOD (143,119,72)
		    0x79334A, 0x9C6D43, 0xC79791, 0x8F7748,
		    // ID 14 вЂ” QUARTZ (255,252,245)
		    0x87857E, 0xB4B1AB, 0xDCDBD1, 0xFFFCF5,
		    // ID 15 вЂ” ADOBE (216,127,51)
		    0x72431B, 0x985924, 0xD87F33, 0xD87F33,
		    // ID 16 вЂ” MAGENTA (178,76,216)
		    0x5E2872, 0x7D3598, 0xB24CD8, 0xB24CD8,
		    // ID 17 вЂ” LIGHT BLUE (102,153,216)
		    0x365172, 0x436C98, 0x6699D8, 0x6699D8,
		    // ID 18 вЂ” YELLOW (229,229,51)
		    0xA1A124, 0xC5C52C, 0xE5E533, 0xE5E533,
		    // ID 19 вЂ” LIME (127,204,25)
		    0x79791B, 0x599011, 0x7FCC19, 0x7FCC19,
		    // ID 20 вЂ” PINK (242,127,165)
		    0xAA5974, 0xD06D8E, 0xF27FA5, 0xF27FA5,
		    // ID 21 вЂ” GRAY (76,76,76)
		    0x353535, 0x4C4C4C, 0x6C6C6C, 0x4C4C4C,
		    // ID 22 вЂ” LIGHT_GRAY (153,153,153)
		    0x414141, 0x848484, 0x999999, 0x999999,
		    // ID 23 вЂ” CYAN (76,127,153)
		    0x284351, 0x35596C, 0x4C7F99, 0x4C7F99,
		    // ID 24 вЂ” PURPLE (127,63,178)
		    0x43215E, 0x592C7D, 0x7F3FB2, 0x7F3FB2,
		    // ID 25 вЂ” BLUE (51,76,178)
		    0x24357D, 0x6D3699, 0x334CB2, 0x334CB2,
		    // ID 26 вЂ” BROWN (102,76,51)
		    0x36281B, 0x4B3F26, 0x664C33, 0x664C33,
		    // ID 27 вЂ” GREEN (102,127,51)
		    0x485924, 0x586D2C, 0x667F33, 0x667F33,
		    // ID 28 вЂ” RED (153,51,51)
		    0x6C2424, 0x842C2C, 0x993333, 0x993333,
		    // ID 29 вЂ” BLACK (25,25,25)
		    0x111111, 0x151515, 0x191919, 0x191919,
		    // ID 30 вЂ” GOLD (250,238,77)
		    0xB0A836, 0xD7CD42, 0xFAEE4D, 0xFAEE4D,
		    // ID 31 вЂ” DIAMOND (92,219,213)
		    0x409A96, 0x4FBFB7, 0x5CDBD5, 0x5CDBD5,
		    // ID 32 вЂ” LAPIS (74,128,255)
		    0x307370, 0x3F6EDC, 0x4A80FF, 0x4A80FF,
		    // ID 33 вЂ” EMERALD (0,217,58)
		    0x0F585E, 0x0E7F5D, 0x00D93A, 0x00D93A,
		    // ID 34 вЂ” PODZOL (129,86,49)
		    0x815631, 0x703919, 0xD1B1A1, 0xD1B1A1,
		    // ID 35 вЂ” NETHERRACK (112,2,0)
		    0x7E0100, 0x700200, 0x700200, 0x700200,
		    // ID 36 вЂ” WHITE TERRACOTTA (209,177,161)
		    0x937C71, 0xB4988A, 0xD1B1A1, 0xD1B1A1,
		    // ID 37 вЂ” ORANGE TERRACOTTA (159,82,36)
		    0x6E5D55, 0x703919, 0x9F5224, 0x9F5224,
		    // ID 38 вЂ” MAGENTA TERRACOTTA (149,87,108)
		    0x89461F, 0x95576C, 0x95576C, 0x95576C,
		    // ID 39 вЂ” LIGHT BLUE TERRACOTTA (112,108,138)
		    0x473833, 0x4F4C61, 0x706C8A, 0x706C8A,
		    // ID 40 вЂ” YELLOW TERRACOTTA (186,133,36)
		    0x3D4040, 0x876B62, 0xBA8524, 0xBA8524,
		    // ID 41 вЂ” LIGHT GREEN TERRACOTTA (103,117,53)
		    0x2E3030, 0x4C4F4F, 0x677535, 0x677535,
		    // ID 42 вЂ” PINK TERRACOTTA (160,77,78)
		    0x56333E, 0x693E4B, 0xA04D4E, 0xA04D4E,
		    // ID 43 вЂ” GRAY TERRACOTTA (57,41,35)
		    0x3B3949, 0x7A4958, 0x392923, 0x392923,
		    // ID 44 вЂ” LIGHT GRAY TERRACOTTA (135,107,98)
		    0x0E1512, 0x1E1512, 0x876B62, 0x876B62,
		    // ID 45 вЂ” CYAN TERRACOTTA (87,92,92)
		    0x281C18, 0x31231E, 0x575C5C, 0x575C5C,
		    // ID 46 вЂ” PURPLE TERRACOTTA (122,73,88)
		    0x1E1512, 0x542829, 0x7A4958, 0x7A4958,
		    // ID 47 вЂ” BLUE TERRACOTTA (76,62,92)
		    0x1F120D, 0x372B40, 0x4C3E5C, 0x4C3E5C,
		    // ID 48 вЂ” BROWN TERRACOTTA (76,50,35)
		    0x130B08, 0x281C18, 0x4C3223, 0x4C3223,
		    // ID 49 вЂ” GREEN TERRACOTTA (76,82,42)
		    0x281A12, 0x35391D, 0x4C522A, 0x4C522A,
		    // ID 50 вЂ” RED TERRACOTTA (142,60,46)
		    0x642A20, 0x7A3327, 0x8E3C2E, 0x8E3C2E,
		    // ID 51 вЂ” BLACK TERRACOTTA (37,22,16)
		    0x1F120D, 0x1F120D, 0x251610, 0x251610,
		    // ID 52 вЂ” CRIMSON NYLIUM (189,48,49)
		    0x852122, 0xA3292A, 0xBD3031, 0xBD3031,
		    // ID 53 вЂ” CRIMSON STEM (48,63,97)
		    0x126C73, 0x0B4246, 0x943F61, 0x943F61,
		    // ID 54 вЂ” CRIMSON HYPHAE (92,25,29)
		    0x0D0F0B, 0x0D0F0B, 0x5C191D, 0x5C191D,
		    // ID 55 вЂ” WARPED NYLIUM (22,126,134)
		    0x0E1512, 0x0E1512, 0x167E86, 0x167E86,
		    // ID 56 вЂ” WARPED STEM (58,142,140)
		    0x0E1512, 0x0E1512, 0x3A8E8C, 0x3A8E8C,
		    // ID 57 вЂ” WARPED HYPHAE (86,44,62)
		    0x0E1512, 0x0E1512, 0x562C3E, 0x562C3E,
		    // ID 58 вЂ” WARPED WART (20,180,133)
		    0x0E1512, 0x0E1512, 0x14B485, 0x14B485,
		    // ID 59 вЂ” DEEPSLATE (100,100,100)
		    0x0E1512, 0x0E1512, 0x646464, 0x646464,
		    // ID 60 вЂ” RAW IRON (216,175,147)
		    0x0E1512, 0x0E1512, 0xD8AF93, 0xD8AF93,
		    // ID 61 вЂ” GLOW LICHIEN (127,167,150)
		    0x0E1512, 0x0E1512, 0x7FA796, 0x7FA796
		};

	private WorldEditPlugin worldedit;
	
	public void onEnable() {
		this.migrateLegacyDataFolder();
		plugin = this;
		this.protocolManager = ProtocolLibrary.getProtocolManager();
		this.configManager = new ConfigManager(this);
		this.posterManager = new PosterManager(this);
		this.creatorFrameService = new CreatorFrameService(this);
		this.mapManager = new MapManager(this);

		PluginManager pluginManager = Bukkit.getPluginManager();
		try {
			String pac = "net.enelson.sopposters.listeners";
			for (ClassPath.ClassInfo clazzInfo : ClassPath.from(getClassLoader()).getTopLevelClasses(pac)) {
				Class<?> clazz = Class.forName(clazzInfo.getName());
				if (Listener.class.isAssignableFrom(clazz)) {
					pluginManager.registerEvents((Listener) clazz.getDeclaredConstructor().newInstance(), this);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		MainCommand mainCommand = new MainCommand();
		this.bindCommand("langmap", mainCommand);
		this.bindCommand("posters", mainCommand);

		ProtocolManager plib = ProtocolLibrary.getProtocolManager();
		plib.addPacketListener(new IFrameInteractHandler(this));
		//plib.addPacketListener(new Test(this));
		
		this.worldedit = (WorldEditPlugin)Bukkit.getServer().getPluginManager().getPlugin("WorldEdit");
		Message.updateLocaleFile();
		this.startLanguageRefreshTask();
		this.startAnimationTask();
	}

	public static SopPosters getInstance() {
		return plugin;
	}
	
	public void onDisable() {
		this.stopLanguageRefreshTask();
		this.stopAnimationTask();
		if (this.mapManager != null) {
			this.mapManager.deInit();
		}
	}

	public void reloadPlugin() {
		this.stopLanguageRefreshTask();
		this.stopAnimationTask();
		if (this.mapManager != null) {
			this.mapManager.deInit();
		}
		this.configManager.reloadConfigs();
		this.posterManager = new PosterManager(this);
		this.mapManager = new MapManager(this);
		this.startLanguageRefreshTask();
		this.startAnimationTask();
	}

	private void startLanguageRefreshTask() {
		long intervalSeconds = this.configManager.getConfigs().getLong("language-refresh.interval-seconds", 2L);
		if (intervalSeconds < 1L) {
			intervalSeconds = 1L;
		}

		final long periodTicks = intervalSeconds * 20L;
		this.languageRefreshTask = Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
			@Override
			public void run() {
				if (mapManager == null) {
					return;
				}
				Bukkit.getOnlinePlayers().forEach(player -> mapManager.updatePlayerMapsIfLanguageChanged(player));
			}
		}, periodTicks, periodTicks);
	}

	private void startAnimationTask() {
		long intervalTicks = this.configManager.getConfigs().getLong("animations.interval-ticks", 2L);
		if (intervalTicks < 1L) {
			intervalTicks = 1L;
		}
		final long taskIntervalTicks = intervalTicks;
		this.animationTick = 0L;
		this.animationTask = Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
			@Override
			public void run() {
				if (mapManager == null) {
					return;
				}
				animationTick++;
				mapManager.tickAnimations(animationTick);
			}
		}, taskIntervalTicks, taskIntervalTicks);
	}

	private void stopLanguageRefreshTask() {
		if (this.languageRefreshTask != null) {
			this.languageRefreshTask.cancel();
			this.languageRefreshTask = null;
		}
	}

	private void stopAnimationTask() {
		if (this.animationTask != null) {
			this.animationTask.cancel();
			this.animationTask = null;
		}
	}

	private void migrateLegacyDataFolder() {
		java.io.File currentFolder = this.getDataFolder();
		java.io.File legacyFolder = new java.io.File(this.getDataFolder().getParentFile(), "SopLocalesImagesAddon");
		if (currentFolder.exists()) {
			return;
		}
		if (!legacyFolder.exists() || legacyFolder.equals(currentFolder)) {
			return;
		}
		legacyFolder.renameTo(currentFolder);
	}

	private void bindCommand(String name, MainCommand executor) {
		PluginCommand command = getCommand(name);
		if (command == null) {
			return;
		}
		command.setExecutor(executor);
		command.setTabCompleter(executor);
	}

	public ConfigManager getConfigManager() {
		return this.configManager;
	}

	public ProtocolManager getProtocolManager() {
		return this.protocolManager;
	}

	public MapManager getMapManager() {
		return this.mapManager;
	}

	public PosterManager getPosterManager() {
		return this.posterManager;
	}

	public CreatorFrameService getCreatorFrameService() {
		return this.creatorFrameService;
	}

	public int[] getMapColors() {
		return this.mapColors;
	}

	public WorldEditPlugin getWorldedit() {
		return this.worldedit;
	}

	public boolean isPacketDebugEnabled() {
		return this.configManager != null && this.configManager.getConfigs().getBoolean("debug.packets", false);
	}

	public boolean isMapUpdateDebugEnabled() {
		return this.configManager != null && this.configManager.getConfigs().getBoolean("debug.map-updates", false);
	}
}
