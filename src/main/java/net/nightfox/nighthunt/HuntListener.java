package net.nightfox.nighthunt;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.time.Duration;
import java.util.List;

public final class HuntListener implements Listener {

    private final NightHuntPlugin plugin;
    private final HeadStore store;

    public HuntListener(NightHuntPlugin plugin, HeadStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    private static boolean isHead(Block block) {
        return block.getType() == Material.PLAYER_HEAD || block.getType() == Material.PLAYER_WALL_HEAD;
    }

    private boolean hunt(Block block) {
        return isHead(block) && store.at(block) != null;
    }

    @EventHandler
    public void onClick(PlayerInteractEvent e) {
        Block block = e.getClickedBlock();
        if (block == null || e.getHand() != EquipmentSlot.HAND || !hunt(block)) {
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK && e.getAction() != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        e.setCancelled(true);
        collect(e.getPlayer(), store.at(block), block);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (hunt(e.getBlock())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(this::hunt);
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(this::hunt);
    }

    @EventHandler
    public void onPistonExtend(BlockPistonExtendEvent e) {
        if (e.getBlocks().stream().anyMatch(this::hunt)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPistonRetract(BlockPistonRetractEvent e) {
        if (e.getBlocks().stream().anyMatch(this::hunt)) {
            e.setCancelled(true);
        }
    }

    private void collect(Player player, String id, Block block) {
        if (store.has(player.getUniqueId(), id)) {
            player.sendMessage(plugin.msg("already"));
            play(player, "already", 0.8f, 0.6f);
            return;
        }
        store.mark(player.getUniqueId(), player.getName(), id);
        int found = store.count(player.getUniqueId());
        int total = store.total();
        var bar = Placeholder.parsed("bar", plugin.bar(found, total));
        var f = Placeholder.unparsed("found", String.valueOf(found));
        var t = Placeholder.unparsed("total", String.valueOf(total));
        player.showTitle(Title.title(plugin.msg("found-title"), plugin.msg("found-subtitle", f, t, bar),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1800), Duration.ofMillis(400))));
        player.sendMessage(plugin.msg("found-chat", f, t));
        play(player, "found", 1f, 1.2f);
        block.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 0.5, 0.5), 20, 0.3, 0.3, 0.3, 0);

        runCommands(plugin.getConfig().getStringList("each-head"), player, found);
        ConfigurationSection reward = plugin.getConfig().getConfigurationSection("rewards." + found);
        if (reward != null) {
            giveReward(player, reward, found);
        } else if (found >= total) {
            player.sendMessage(plugin.msg("complete"));
        } else {
            nextReward(player, found);
        }
    }

    private void giveReward(Player player, ConfigurationSection reward, int found) {
        var count = Placeholder.unparsed("count", String.valueOf(found));
        var name = Placeholder.unparsed("player", player.getName());
        String message = reward.getString("message", "");
        if (!message.isEmpty()) {
            player.sendMessage(plugin.parse(message, count, name));
        }
        String broadcast = reward.getString("broadcast", "");
        if (!broadcast.isEmpty()) {
            Bukkit.broadcast(plugin.parse(broadcast, count, name));
        }
        play(player, "reward", 1f, 1f);
        runCommands(reward.getStringList("commands"), player, found);
    }

    private void nextReward(Player player, int found) {
        ConfigurationSection rewards = plugin.getConfig().getConfigurationSection("rewards");
        if (rewards == null) {
            return;
        }
        int next = rewards.getKeys(false).stream().filter(k -> k.matches("\\d+")).mapToInt(Integer::parseInt)
                .filter(n -> n > found).min().orElse(-1);
        if (next > 0) {
            player.sendMessage(plugin.msg("next-reward", Placeholder.unparsed("missing", String.valueOf(next - found)),
                    Placeholder.unparsed("next", String.valueOf(next))));
        }
    }

    private void runCommands(List<String> commands, Player player, int found) {
        for (String raw : commands) {
            String cmd = raw.replace("{player}", player.getName()).replace("{count}", String.valueOf(found)).trim();
            if (!cmd.isEmpty()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.startsWith("/") ? cmd.substring(1) : cmd);
            }
        }
    }

    private void play(Player player, String key, float volume, float pitch) {
        String sound = plugin.getConfig().getString("sounds." + key, "");
        if (!sound.isEmpty()) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }
}
