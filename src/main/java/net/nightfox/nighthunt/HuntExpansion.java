package net.nightfox.nighthunt;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class HuntExpansion extends PlaceholderExpansion {

    private final NightHuntPlugin plugin;
    private final HeadStore store;

    public HuntExpansion(NightHuntPlugin plugin, HeadStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    @Override
    public String getIdentifier() {
        return "nighthunt";
    }

    @Override
    public String getAuthor() {
        return "NightFox";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        String key = params.toLowerCase(Locale.ROOT);
        if (key.equals("total")) {
            return String.valueOf(store.total());
        }
        if (key.startsWith("top_")) {
            return top(key);
        }
        if (player == null) {
            return "";
        }
        int found = store.count(player.getUniqueId());
        int total = store.total();
        return switch (key) {
            case "found" -> String.valueOf(found);
            case "missing" -> String.valueOf(Math.max(0, total - found));
            case "percent" -> String.valueOf(total == 0 ? 0 : found * 100 / total);
            case "bar" -> bar(found, total);
            case "next" -> String.valueOf(next(found));
            case "next_missing" -> {
                int n = next(found);
                yield n < 0 ? "0" : String.valueOf(n - found);
            }
            case "done" -> String.valueOf(total > 0 && found >= total);
            default -> null;
        };
    }

    private int next(int found) {
        ConfigurationSection rewards = plugin.getConfig().getConfigurationSection("rewards");
        if (rewards == null) {
            return -1;
        }
        return rewards.getKeys(false).stream().filter(k -> k.matches("\\d+")).mapToInt(Integer::parseInt)
                .filter(n -> n > found).min().orElse(-1);
    }

    private String bar(int found, int total) {
        int cells = 10;
        int filled = total == 0 ? 0 : Math.min(cells, (int) Math.round(cells * (double) found / total));
        return "§a" + "▮".repeat(filled) + "§8" + "▮".repeat(cells - filled);
    }

    private String top(String key) {
        String[] p = key.split("_");
        if (p.length != 3 || !p[1].matches("\\d{1,2}")) {
            return null;
        }
        List<UUID> ranking = store.ranking();
        int pos = Integer.parseInt(p[1]);
        if (pos < 1 || pos > ranking.size()) {
            return p[2].equals("found") ? "0" : "-";
        }
        UUID id = ranking.get(pos - 1);
        return switch (p[2]) {
            case "name" -> store.name(id);
            case "found" -> String.valueOf(store.count(id));
            default -> null;
        };
    }
}
