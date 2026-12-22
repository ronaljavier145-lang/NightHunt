package net.nightfox.nighthunt;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class HeadStore {

    public record Head(String id, String world, int x, int y, int z) {
        public Location location(World w) {
            return new Location(w, x, y, z);
        }
    }

    private final NightHuntPlugin plugin;
    private final File headsFile;
    private final File dataFile;
    private final Map<String, Head> heads = new LinkedHashMap<>();
    private final Map<String, String> byPlace = new HashMap<>();
    private final Map<UUID, Set<String>> found = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private int counter;

    public HeadStore(NightHuntPlugin plugin) {
        this.plugin = plugin;
        this.headsFile = new File(plugin.getDataFolder(), "heads.yml");
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
    }

    private static String key(String world, int x, int y, int z) {
        return world + ";" + x + ";" + y + ";" + z;
    }

    public void load() {
        heads.clear();
        byPlace.clear();
        found.clear();
        names.clear();
        YamlConfiguration hy = YamlConfiguration.loadConfiguration(headsFile);
        counter = hy.getInt("counter", 0);
        ConfigurationSection hs = hy.getConfigurationSection("heads");
        if (hs != null) {
            for (String id : hs.getKeys(false)) {
                ConfigurationSection c = hs.getConfigurationSection(id);
                if (c != null) {
                    Head h = new Head(id, c.getString("world", "world"), c.getInt("x"), c.getInt("y"), c.getInt("z"));
                    heads.put(id, h);
                    byPlace.put(key(h.world(), h.x(), h.y(), h.z()), id);
                }
            }
        }
        YamlConfiguration dy = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection ps = dy.getConfigurationSection("players");
        if (ps != null) {
            for (String raw : ps.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(raw);
                    names.put(uuid, ps.getString(raw + ".name", raw));
                    found.put(uuid, new HashSet<>(ps.getStringList(raw + ".found")));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public void save() {
        YamlConfiguration hy = new YamlConfiguration();
        hy.set("counter", counter);
        for (Head h : heads.values()) {
            String p = "heads." + h.id();
            hy.set(p + ".world", h.world());
            hy.set(p + ".x", h.x());
            hy.set(p + ".y", h.y());
            hy.set(p + ".z", h.z());
        }
        YamlConfiguration dy = new YamlConfiguration();
        for (Map.Entry<UUID, Set<String>> e : found.entrySet()) {
            String p = "players." + e.getKey();
            dy.set(p + ".name", names.getOrDefault(e.getKey(), e.getKey().toString()));
            dy.set(p + ".found", new ArrayList<>(e.getValue()));
        }
        try {
            hy.save(headsFile);
            dy.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("No se pudo guardar los datos: " + ex.getMessage());
        }
    }

    public Head add(Block block) {
        String id = "h" + (++counter);
        Head h = new Head(id, block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        heads.put(id, h);
        byPlace.put(key(h.world(), h.x(), h.y(), h.z()), id);
        save();
        return h;
    }

    public void remove(String id) {
        Head h = heads.remove(id);
        if (h != null) {
            byPlace.remove(key(h.world(), h.x(), h.y(), h.z()));
            found.values().forEach(s -> s.remove(id));
            save();
        }
    }

    public String at(Block block) {
        return byPlace.get(key(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()));
    }

    public Head get(String id) {
        return heads.get(id);
    }

    public List<Head> all() {
        return new ArrayList<>(heads.values());
    }

    public int total() {
        return heads.size();
    }

    public int count(UUID player) {
        Set<String> s = found.get(player);
        return s == null ? 0 : (int) s.stream().filter(heads::containsKey).count();
    }

    public boolean mark(UUID player, String name, String id) {
        names.put(player, name);
        boolean added = found.computeIfAbsent(player, k -> new HashSet<>()).add(id);
        if (added) {
            save();
        }
        return added;
    }

    public boolean has(UUID player, String id) {
        Set<String> s = found.get(player);
        return s != null && s.contains(id);
    }

    public void reset(UUID player) {
        found.remove(player);
        save();
    }

    public UUID byName(String name) {
        for (Map.Entry<UUID, String> e : names.entrySet()) {
            if (e.getValue().equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        return null;
    }

    public String name(UUID id) {
        return names.getOrDefault(id, id.toString());
    }

    public List<UUID> ranking() {
        return found.keySet().stream()
                .filter(u -> count(u) > 0)
                .sorted((a, b) -> Integer.compare(count(b), count(a)))
                .toList();
    }
}
