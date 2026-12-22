package net.nightfox.nighthunt;

import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Skull;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Rotatable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class HuntCommand implements TabExecutor {

    private static final List<String> SUBS = List.of("progress", "top", "place", "skin", "theme", "themes", "remove", "list", "tp", "reset", "reload");
    private static final List<String> ADMIN = List.of("place", "skin", "theme", "themes", "remove", "list", "tp", "reset", "reload");

    private final NightHuntPlugin plugin;
    private final HeadStore store;

    public HuntCommand(NightHuntPlugin plugin, HeadStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "progress" : args[0].toLowerCase(Locale.ROOT);
        if (ADMIN.contains(sub) && !sender.hasPermission("nighthunt.admin")) {
            sender.sendMessage(plugin.msg("no-permission"));
            return true;
        }
        if (!sender.hasPermission("nighthunt.use") && !sender.hasPermission("nighthunt.admin")) {
            sender.sendMessage(plugin.msg("no-permission"));
            return true;
        }
        switch (sub) {
            case "progress" -> progress(sender, args);
            case "top" -> top(sender);
            case "place" -> place(sender, args);
            case "skin" -> skin(sender, args);
            case "theme" -> theme(sender, args);
            case "themes" -> themes(sender);
            case "remove" -> remove(sender);
            case "list" -> list(sender);
            case "tp" -> tp(sender, args);
            case "reset" -> reset(sender, args);
            case "reload" -> {
                plugin.reload();
                sender.sendMessage(plugin.msg("reloaded", Placeholder.unparsed("total", String.valueOf(store.total()))));
            }
            default -> sender.sendMessage(plugin.msg("usage"));
        }
        return true;
    }

    private void progress(CommandSender sender, String[] args) {
        UUID id;
        String name;
        if (args.length > 1) {
            id = store.byName(args[1]);
            name = args[1];
            if (id == null) {
                sender.sendMessage(plugin.msg("unknown-player"));
                return;
            }
        } else if (sender instanceof Player p) {
            id = p.getUniqueId();
            name = p.getName();
        } else {
            sender.sendMessage(plugin.msg("players-only"));
            return;
        }
        int found = store.count(id);
        sender.sendMessage(plugin.msg("progress", Placeholder.unparsed("player", name), Placeholder.unparsed("found", String.valueOf(found)),
                Placeholder.unparsed("total", String.valueOf(store.total())), Placeholder.parsed("bar", plugin.bar(found, store.total()))));
    }

    private void top(CommandSender sender) {
        sender.sendMessage(plugin.msg("top-header"));
        List<UUID> ranking = store.ranking();
        for (int i = 0; i < Math.min(10, ranking.size()); i++) {
            UUID id = ranking.get(i);
            sender.sendMessage(plugin.msg("top-entry", Placeholder.unparsed("pos", String.valueOf(i + 1)),
                    Placeholder.unparsed("player", store.name(id)), Placeholder.unparsed("found", String.valueOf(store.count(id)))));
        }
    }

    private void place(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.msg("players-only"));
            return;
        }
        Pick pick = pick(sender, args, 1);
        if (pick == null) {
            return;
        }
        String url = pick.url();
        RayTraceResult hit = player.rayTraceBlocks(6);
        if (hit == null || hit.getHitBlock() == null || hit.getHitBlockFace() == null || hit.getHitBlockFace() == BlockFace.DOWN) {
            sender.sendMessage(plugin.msg("cant-place"));
            return;
        }
        Block target = hit.getHitBlock().getRelative(hit.getHitBlockFace());
        if (!target.getType().isAir() || store.at(target) != null) {
            sender.sendMessage(plugin.msg("cant-place"));
            return;
        }
        BlockFace face = hit.getHitBlockFace();
        if (face == BlockFace.UP) {
            target.setType(Material.PLAYER_HEAD, false);
            Rotatable data = (Rotatable) target.getBlockData();
            data.setRotation(player.getFacing().getOppositeFace());
            target.setBlockData(data, false);
        } else {
            target.setType(Material.PLAYER_WALL_HEAD, false);
            Directional data = (Directional) target.getBlockData();
            data.setFacing(face);
            target.setBlockData(data, false);
        }
        Skull skull = (Skull) target.getState();
        skull.setPlayerProfile(plugin.profile(url));
        skull.update(true, false);
        HeadStore.Head head = store.add(target);
        sender.sendMessage(plugin.msg("placed", Placeholder.unparsed("id", head.id()), Placeholder.unparsed("total", String.valueOf(store.total()))));
    }

    private record Pick(String theme, String url) {
    }

    private Pick pick(CommandSender sender, String[] args, int from) {
        String theme = plugin.defaultTheme();
        String index = null;
        if (args.length > from) {
            String found = plugin.findTheme(args[from]);
            if (found != null) {
                theme = found;
                index = args.length > from + 1 ? args[from + 1] : null;
            } else if (args[from].matches("\\d{1,3}")) {
                index = args[from];
            } else {
                badTheme(sender);
                return null;
            }
        }
        List<String> textures = plugin.textures(theme);
        if (textures.isEmpty()) {
            badTheme(sender);
            return null;
        }
        if (index == null) {
            return new Pick(theme, textures.get(ThreadLocalRandom.current().nextInt(textures.size())));
        }
        int n = index.matches("\\d{1,3}") ? Integer.parseInt(index) : -1;
        if (n < 1 || n > textures.size()) {
            sender.sendMessage(plugin.msg("bad-index", Placeholder.unparsed("max", String.valueOf(textures.size()))));
            return null;
        }
        return new Pick(theme, textures.get(n - 1));
    }

    private void badTheme(CommandSender sender) {
        sender.sendMessage(plugin.msg("bad-theme", Placeholder.unparsed("themes", String.join(", ", plugin.themeNames()))));
    }

    private boolean applySkin(Block block, String url) {
        if (block == null || (block.getType() != Material.PLAYER_HEAD && block.getType() != Material.PLAYER_WALL_HEAD)) {
            return false;
        }
        Skull skull = (Skull) block.getState();
        skull.setPlayerProfile(plugin.profile(url));
        skull.update(true, false);
        return true;
    }

    private Block blockOf(HeadStore.Head h) {
        World world = Bukkit.getWorld(h.world());
        return world == null ? null : world.getBlockAt(h.x(), h.y(), h.z());
    }

    private void skin(CommandSender sender, String[] args) {
        Block block;
        String id;
        int from = 1;
        HeadStore.Head byId = args.length > 1 ? store.get(args[1].toLowerCase(Locale.ROOT)) : null;
        if (byId != null) {
            block = blockOf(byId);
            id = byId.id();
            from = 2;
        } else if (sender instanceof Player player) {
            block = player.getTargetBlockExact(6);
            id = block == null ? null : store.at(block);
        } else {
            sender.sendMessage(plugin.msg("players-only"));
            return;
        }
        if (id == null) {
            sender.sendMessage(plugin.msg("not-a-head"));
            return;
        }
        Pick pick = pick(sender, args, from);
        if (pick == null) {
            return;
        }
        if (!applySkin(block, pick.url())) {
            sender.sendMessage(plugin.msg("no-head-here"));
            return;
        }
        sender.sendMessage(plugin.msg("skinned", Placeholder.unparsed("id", id), Placeholder.unparsed("theme", pick.theme())));
    }

    private void theme(CommandSender sender, String[] args) {
        String theme = args.length > 1 ? plugin.findTheme(args[1]) : null;
        if (theme == null || plugin.textures(theme).isEmpty()) {
            badTheme(sender);
            return;
        }
        List<String> textures = plugin.textures(theme);
        int done = 0;
        for (HeadStore.Head h : store.all()) {
            if (applySkin(blockOf(h), textures.get(ThreadLocalRandom.current().nextInt(textures.size())))) {
                done++;
            }
        }
        sender.sendMessage(plugin.msg("theme-applied", Placeholder.unparsed("theme", theme), Placeholder.unparsed("count", String.valueOf(done))));
    }

    private void themes(CommandSender sender) {
        sender.sendMessage(plugin.msg("themes-header"));
        for (String name : plugin.themeNames()) {
            sender.sendMessage(plugin.msg("themes-entry", Placeholder.unparsed("theme", name),
                    Placeholder.unparsed("count", String.valueOf(plugin.textures(name).size()))));
        }
    }
    private void remove(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.msg("players-only"));
            return;
        }
        Block block = player.getTargetBlockExact(6);
        String id = block == null ? null : store.at(block);
        if (id == null) {
            sender.sendMessage(plugin.msg("not-a-head"));
            return;
        }
        block.setType(Material.AIR);
        store.remove(id);
        sender.sendMessage(plugin.msg("removed", Placeholder.unparsed("id", id), Placeholder.unparsed("total", String.valueOf(store.total()))));
    }

    private void list(CommandSender sender) {
        if (store.total() == 0) {
            sender.sendMessage(plugin.msg("no-heads"));
            return;
        }
        sender.sendMessage(plugin.msg("list-header", Placeholder.unparsed("total", String.valueOf(store.total()))));
        for (HeadStore.Head h : store.all()) {
            sender.sendMessage(plugin.msg("list-entry", Placeholder.unparsed("id", h.id()), Placeholder.unparsed("world", h.world()),
                    Placeholder.unparsed("x", String.valueOf(h.x())), Placeholder.unparsed("y", String.valueOf(h.y())),
                    Placeholder.unparsed("z", String.valueOf(h.z()))).clickEvent(ClickEvent.runCommand("/nighthunt tp " + h.id())));
        }
    }

    private void tp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.msg("players-only"));
            return;
        }
        HeadStore.Head h = args.length > 1 ? store.get(args[1].toLowerCase(Locale.ROOT)) : null;
        World world = h == null ? null : Bukkit.getWorld(h.world());
        if (h == null || world == null) {
            sender.sendMessage(plugin.msg("not-found"));
            return;
        }
        Location at = h.location(world).add(0.5, 0, 2.5);
        player.teleportAsync(at);
        sender.sendMessage(plugin.msg("teleported", Placeholder.unparsed("id", h.id())));
    }

    private void reset(CommandSender sender, String[] args) {
        UUID id = args.length > 1 ? store.byName(args[1]) : null;
        if (id == null) {
            sender.sendMessage(plugin.msg("unknown-player"));
            return;
        }
        store.reset(id);
        sender.sendMessage(plugin.msg("reset-done", Placeholder.unparsed("player", args[1])));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> options = new ArrayList<>();
        boolean admin = sender.hasPermission("nighthunt.admin");
        if (args.length == 1) {
            SUBS.stream().filter(s -> admin || !ADMIN.contains(s)).forEach(options::add);
        } else if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "place" -> options.addAll(plugin.themeNames());
                case "theme" -> options.addAll(plugin.themeNames());
                case "skin" -> {
                    store.all().forEach(h -> options.add(h.id()));
                    options.addAll(plugin.themeNames());
                }
                case "tp" -> store.all().forEach(h -> options.add(h.id()));
                case "progress", "reset" -> Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
                default -> {
                }
            }
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("place") || args[0].equalsIgnoreCase("skin"))) {
            String th = plugin.findTheme(args[1]);
            if (th != null) {
                for (int i = 1; i <= plugin.textures(th).size(); i++) {
                    options.add(String.valueOf(i));
                }
            }
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }
}
