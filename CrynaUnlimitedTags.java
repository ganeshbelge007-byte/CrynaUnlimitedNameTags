package com.cryna.unlimitedtags;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class CrynaUnlimitedTags extends JavaPlugin implements Listener, CommandExecutor {
    private final MiniMessage mini = MiniMessage.miniMessage();
    private final Map<UUID, String[]> customTags = new ConcurrentHashMap<>();
    private final Set<UUID> hidden = ConcurrentHashMap.newKeySet();
    private Scoreboard board;

    @Override public void onEnable() {
        saveDefaultConfig();
        board = Bukkit.getScoreboardManager().getMainScoreboard();
        Objects.requireNonNull(getCommand("cut")).setExecutor(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        for (Player player : Bukkit.getOnlinePlayers()) apply(player);
        long interval = Math.max(20L, getConfig().getLong("update-interval-ticks", 40L));
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) apply(player);
        }, interval, interval);
        getLogger().info("CrynaUnlimitedTags 2.0.4 enabled.");
    }

    @Override public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) removeEntry(p);
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(this, () -> apply(e.getPlayer()), 2L);
    }
    @EventHandler public void onQuit(PlayerQuitEvent e) { removeEntry(e.getPlayer()); }
    @EventHandler public void onWorld(PlayerChangedWorldEvent e) { apply(e.getPlayer()); }
    @EventHandler public void onRespawn(PlayerRespawnEvent e) {
        Bukkit.getScheduler().runTaskLater(this, () -> apply(e.getPlayer()), 2L);
    }

    private void apply(Player player) {
        String[] custom = customTags.get(player.getUniqueId());
        String prefix;
        String suffix;
        if (custom != null) {
            prefix = custom[0]; suffix = custom[1];
        } else {
            ConfigurationSection groups = getConfig().getConfigurationSection("groups");
            String selected = null;
            int best = Integer.MIN_VALUE;
            if (groups != null) {
                for (String key : groups.getKeys(false)) {
                    ConfigurationSection group = groups.getConfigurationSection(key);
                    if (group == null) continue;
                    String permission = group.getString("permission", "");
                    int priority = group.getInt("priority", 0);
                    if (!permission.isBlank() && player.hasPermission(permission) && priority > best) {
                        selected = key; best = priority;
                    }
                }
            }
            ConfigurationSection section = selected == null ? null : groups.getConfigurationSection(selected);
            prefix = section == null ? getConfig().getString("default.prefix", "") : section.getString("prefix", "");
            suffix = section == null ? getConfig().getString("default.suffix", "") : section.getString("suffix", "");
        }

        String teamName = "cut_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = board.getTeam(teamName);
        if (team == null) team = board.registerNewTeam(teamName);
        team.addEntry(player.getName());
        team.prefix(legacy(prefix));
        team.suffix(legacy(suffix));
        if (hidden.contains(player.getUniqueId())) {
            player.setScoreboard(board);
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        } else {
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        }
        if (player.getScoreboard() != board) player.setScoreboard(board);
    }

    private String legacy(String input) {
        try {
            Component c = mini.deserialize(input == null ? "" : input);
            return LegacyComponentSerializer.legacySection().serialize(c);
        } catch (Exception ex) {
            return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
        }
    }

    private void removeEntry(Player player) {
        for (Team team : board.getTeams()) {
            if (team.getName().startsWith("cut_") && team.hasEntry(player.getName())) {
                team.removeEntry(player.getName());
            }
        }
    }

    private Component message(String key) {
        String raw = getConfig().getString("messages." + key, "");
        return mini.deserialize(getConfig().getString("messages.prefix", "") + raw);
    }
    private void send(CommandSender sender, String key) { sender.sendMessage(message(key)); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) { send(sender, "usage"); return true; }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("cut.admin")) { send(sender, "no-permission"); return true; }
            reloadConfig();
            for (Player p : Bukkit.getOnlinePlayers()) apply(p);
            send(sender, "reloaded"); return true;
        }
        if (args[0].equalsIgnoreCase("hide") || args[0].equalsIgnoreCase("show")) {
            if (!(sender instanceof Player p)) { send(sender, "player-only"); return true; }
            if (!sender.hasPermission("cut.use")) { send(sender, "no-permission"); return true; }
            if (args[0].equalsIgnoreCase("hide")) { hidden.add(p.getUniqueId()); send(sender, "hidden"); }
            else { hidden.remove(p.getUniqueId()); send(sender, "shown"); }
            apply(p); return true;
        }
        if (!sender.hasPermission("cut.admin")) { send(sender, "no-permission"); return true; }
        if (args[0].equalsIgnoreCase("set") && args.length >= 3) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { send(sender, "player-not-found"); return true; }
            String prefix = args[2].replace('_', ' ');
            String suffix = args.length >= 4 ? args[3].replace('_', ' ') : "";
            customTags.put(target.getUniqueId(), new String[]{prefix, suffix});
            apply(target);
            sender.sendMessage(mini.deserialize(getConfig().getString("messages.prefix", "") +
                    getConfig().getString("messages.tag-set", "").replace("<player>", target.getName())));
            return true;
        }
        if (args[0].equalsIgnoreCase("clear") && args.length >= 2) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { send(sender, "player-not-found"); return true; }
            customTags.remove(target.getUniqueId()); apply(target);
            sender.sendMessage(mini.deserialize(getConfig().getString("messages.prefix", "") +
                    getConfig().getString("messages.tag-cleared", "").replace("<player>", target.getName())));
            return true;
        }
        send(sender, "usage"); return true;
    }
}
