package nova;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

final class Data {
    static final class Macro { String text; int key; Macro(String t, int k) { text = t; key = k; } }
    static final class Point {
        String name, dim; int x, y, z;
        Point(String n, String d, int x, int y, int z) { name = n; dim = d; this.x = x; this.y = y; this.z = z; }
    }

    List<Macro> macros = new ArrayList<>();
    List<Point> points = new ArrayList<>();

    java.util.Set<String> enabled = new java.util.HashSet<>();
    java.util.Map<String, Integer> binds = new java.util.HashMap<>();
    int color;
    int accent = 0xFF9B6BFF, background = 0xF01B1A20;
    int mapStep = 2, itemRadius = 32, killParticles = 60, auraRadius = 10;
    java.util.Set<String> friends = new java.util.LinkedHashSet<>();
    boolean vanillaMenu;
    int crossShape, crossSize = 4;
    java.util.Set<String> favorites = new java.util.HashSet<>();
    java.util.Set<String> hidden = new java.util.HashSet<>();
    java.util.Map<String, Float> scales = new java.util.HashMap<>();
    float scale(String id) { return scales.getOrDefault(id, 1f); }
    long playSeconds;
    String lastServer = "-", lastPos = "-";
    int lastPing = -1;
    java.util.Map<String, int[]> offsets = new java.util.HashMap<>();
    int[] offset(String id) { return offsets.computeIfAbsent(id, k -> new int[2]); }
    boolean light;

    static Data INSTANCE = load();

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nova.json"); }

    private static Data load() {
        try {
            if (Files.exists(file())) {
                Data d = new Gson().fromJson(Files.readString(file()), Data.class);
                if (d != null) return d;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Nova] config not loaded: " + e);
        }
        return new Data();
    }

    static void save() {
        try { Files.writeString(file(), new Gson().toJson(INSTANCE)); }
        catch (IOException e) { System.err.println("[Nova] config not saved: " + e); }
    }
}
