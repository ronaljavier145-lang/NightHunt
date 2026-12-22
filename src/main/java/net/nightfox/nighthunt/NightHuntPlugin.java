package net.nightfox.nighthunt;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public final class NightHuntPlugin extends JavaPlugin {

    private final MiniMessage mini = MiniMessage.miniMessage();
    private HeadStore store;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        store = new HeadStore(this);
        store.load();
        getServer().getPluginManager().registerEvents(new HuntListener(this, store), this);
        HuntCommand handler = new HuntCommand(this, store);
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new HuntExpansion(this, store).register();
        }
        PluginCommand command = getCommand("nighthunt");
        if (command != null) {
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
    }

    public void reload() {
        reloadConfig();
        store.load();
    }

    public Component msg(String key, TagResolver... extra) {
        return parse(getConfig().getString("messages." + key, key), extra);
    }

    public Component parse(String text, TagResolver... extra) {
        TagResolver prefix = Placeholder.parsed("prefix", getConfig().getString("prefix", ""));
        return mini.deserialize(text, TagResolver.resolver(TagResolver.resolver(extra), prefix));
    }

    public List<String> themeNames() {
        ConfigurationSection section = getConfig().getConfigurationSection("themes");
        return section == null ? List.of() : List.copyOf(section.getKeys(false));
    }

    public List<String> textures(String theme) {
        return getConfig().getStringList("themes." + theme);
    }

    public String defaultTheme() {
        String name = getConfig().getString("default-theme", "");
        return themeNames().contains(name) ? name : themeNames().stream().findFirst().orElse("");
    }

    public String findTheme(String typed) {
        return themeNames().stream().filter(t -> t.equalsIgnoreCase(typed)).findFirst().orElse(null);
    }

    public PlayerProfile profile(String url) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        PlayerProfile profile = Bukkit.createProfile(UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)), "NightHunt");
        profile.setProperty(new ProfileProperty("textures", Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8))));
        return profile;
    }

    public String bar(int found, int total) {
        int cells = 10;
        int filled = total == 0 ? 0 : Math.min(cells, (int) Math.round(cells * (double) found / total));
        return "<green>" + "▮".repeat(filled) + "<dark_gray>" + "▮".repeat(cells - filled);
    }
}
