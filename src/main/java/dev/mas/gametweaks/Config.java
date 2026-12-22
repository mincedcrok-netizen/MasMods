package dev.mas.gametweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Settings live in config/gametweaks.json. Edit it, restart the game. */
public class Config {
	// ---- tree miner ----
	public boolean treeMinerEnabled = true;
	public int treeMaxBlocks = 256;
	/** Only chop trees that have natural (non-persistent) leaves, so your wooden builds are safe. */
	public boolean treeRequireNaturalLeaves = true;
	public int treeMinLeaves = 3;
	public boolean treeDamageTool = true;
	/** Crouch while chopping to replant saplings. */
	public boolean replantOnSneak = true;
	/** Replant even when no sapling is available (saplings are free). Off = uses your inventory or sapling drops from the leaves. */
	public boolean replantFreeSapling = false;
	/** How long (ticks) to wait for sapling drops from decaying leaves before giving up. 600 = 30 seconds. */
	public int replantWaitTicks = 600;
	public boolean fastLeafDecay = true;
	public int leafDecayDelayTicks = 10;
	public int leafBatchPerTick = 40;

	/** Also chop crimson/warped trees and huge mushrooms (with an axe). */
	public boolean treeMinerFungi = true;

	// ---- vein miner ----
	public boolean veinMinerEnabled = true;
	/** true = vein miner is always on (hold the key to pause it). false = only while the key is held. */
	public boolean veinAlwaysOn = true;
	public int veinMaxBlocks = 64;
	public boolean veinDamageTool = true;
	public List<String> veinBlocks = List.of(
		"minecraft:coal_ore", "minecraft:deepslate_coal_ore",
		"minecraft:iron_ore", "minecraft:deepslate_iron_ore",
		"minecraft:copper_ore", "minecraft:deepslate_copper_ore",
		"minecraft:gold_ore", "minecraft:deepslate_gold_ore",
		"minecraft:redstone_ore", "minecraft:deepslate_redstone_ore",
		"minecraft:lapis_ore", "minecraft:deepslate_lapis_ore",
		"minecraft:diamond_ore", "minecraft:deepslate_diamond_ore",
		"minecraft:emerald_ore", "minecraft:deepslate_emerald_ore",
		"minecraft:nether_gold_ore", "minecraft:nether_quartz_ore",
		"minecraft:ancient_debris"
	);

	// ---- excavate enchantment ----
	public boolean excavateEnabled = true;
	/** 1 = 3x3, 2 = 5x5 */
	public int excavateRadius = 1;
	public boolean excavateDamageTool = true;
	/** Crouch to mine just one block even with Excavate. */
	public boolean excavatePauseOnSneak = true;

	// ---- client visuals ----
	/** Fullbright (night vision effect, only on your own screen). Toggle with the Fullbright key. */
	public boolean fullbright = false;

	// ---- inventory tools ----
	/** Hotbar jumps to the fastest tool for the block you start mining (client side). */
	public boolean autoToolSwap = true;
	/** Quick Stack looks for chests/barrels this many blocks around you. */
	public int quickStackRadius = 6;

	// ---- shared ----
	public float exhaustionPerExtraBlock = 0.01f;
	/** All extra drops pop out at the block you actually broke. */
	public boolean pileDrops = true;
	public boolean deathCoords = true;
	/** Right-click a fully grown crop to harvest and replant it. */
	public boolean cropHarvestEnabled = true;

	private transient Set<String> veinSet;

	public Set<String> veinSet() {
		if (veinSet == null) veinSet = new HashSet<>(veinBlocks);
		return veinSet;
	}

	public void save() {
		try {
			Path file = FabricLoader.getInstance().getConfigDir().resolve("gametweaks.json");
			Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(this));
		} catch (Exception e) {
			GameTweaks.LOGGER.error("Could not save gametweaks.json", e);
		}
	}

	public static Config load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("gametweaks.json");
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		Config c = new Config();
		try {
			if (Files.exists(file)) {
				try (Reader r = Files.newBufferedReader(file)) {
					Config loaded = gson.fromJson(r, Config.class);
					if (loaded != null) c = loaded;
				}
			}
			Files.writeString(file, gson.toJson(c)); // rewrite so new options show up
		} catch (Exception e) {
			GameTweaks.LOGGER.error("Could not read/write gametweaks.json, using defaults", e);
		}
		return c;
	}
}
