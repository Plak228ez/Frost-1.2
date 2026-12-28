package frost.visuals;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
	public Map<String, Boolean> on = new HashMap<>();
	public Map<String, int[]> pos = new HashMap<>();
	public String appId = "", autoCommand = "", autoSeconds = "60", clicks = "8";

	public List<Macro> macros = new ArrayList<>();

	public static class Macro {
		/** -1: не назначено; от 0: клавиша; -100 и ниже: кнопка мыши. */
		public int key = -1;
		public boolean on = true;
		public String text = "";
	}

	boolean part(String name) {
		return on.getOrDefault("wm_" + name, true);
	}

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("frostvisuals.json");

	static Config load() {
		try {
			Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
			return c != null ? c : new Config();
		} catch (Exception e) {
			return new Config();
		}
	}

	void save() {
		try {
			Files.writeString(FILE, new Gson().toJson(this));
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	static int number(String s, int def, int min, int max) {
		try {
			return Math.max(min, Math.min(max, Integer.parseInt(s.trim())));
		} catch (NumberFormatException e) {
			return def;
		}
	}
}
