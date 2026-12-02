
package me.xeravo;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.NumberFormat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Scoreboard extends JavaPlugin {

    private final Map<UUID, Integer> money = new HashMap<>();

    @Override
    public void onEnable() {
        getConfig().options().copyDefaults(true);

        for (String key : getConfig().getKeys(false)) {
            if (key.startsWith("money.")) {
                try {
                    money.put(
                        UUID.fromString(key.substring(6)),
                        getConfig().getInt(key)
                    );
                } catch (IllegalArgumentException ignored) {}
            }
        }

        getServer().getPluginManager().registerEvents(
            new org.bukkit.event.Listener() {

                @org.bukkit.event.EventHandler
                public void onJoin(
                    org.bukkit.event.player.PlayerJoinEvent e
                ) {
                    money.putIfAbsent(e.getPlayer().getUniqueId(), 0);
                    updateAll();
                }

                @org.bukkit.event.EventHandler
                public void onQuit(
                    org.bukkit.event.player.PlayerQuitEvent e
                ) {
                    updateAll();
                }

            }, this
        );

        getCommand("para").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player p)) return true;

            p.sendMessage(ChatColor.GREEN + "Paran: "
                + ChatColor.GOLD + formatMoney(getMoney(p)));

            return true;
        });

        getCommand("paraver").setExecutor((sender, command, label, args) -> {
            if (!sender.isOp()) return true;

            if (args.length != 2) {
                sender.sendMessage("/paraver <oyuncu> <miktar>");
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage("Oyuncu bulunamadı.");
                return true;
            }

            try {
                int amount = Integer.parseInt(args[1]);

                if (amount <= 0) return true;

                money.put(
                    target.getUniqueId(),
                    getMoney(target) + amount
                );

                target.sendMessage(ChatColor.GREEN +
                    "+" + formatMoney(amount) + " para kazandın!");

                saveMoney();
                updateAll();

            } catch (NumberFormatException ex) {
                sender.sendMessage("Geçersiz miktar.");
            }

            return true;
        });

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            updateAll();
            saveMoney();
        }, 20L, 20L);

        getLogger().info("Xeravo Scoreboard aktif!");
    }

    private int getMoney(Player p) {
        return money.getOrDefault(p.getUniqueId(), 0);
    }

    private String formatMoney(int amount) {
        return String.format("%,d", amount).replace(',', '.');
    }

    private void saveMoney() {
        for (Map.Entry<UUID, Integer> entry : money.entrySet()) {
            getConfig().set(
                "money." + entry.getKey(),
                entry.getValue()
            );
        }
        saveConfig();
    }

    private void updateAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            updatePlayer(p);
        }
    }

    private void updatePlayer(Player p) {
        Scoreboard board =
            Bukkit.getScoreboardManager().getNewScoreboard();

        Objective obj = board.registerNewObjective(
            "xeravo",
            Criteria.DUMMY,
            ChatColor.GOLD + "" + ChatColor.BOLD +
            getConfig().getString("title", "XERAVO SMP")
        );

        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.numberFormat(NumberFormat.blank());

        int health = (int) Math.ceil(p.getHealth());
        int maxHealth = (int) Math.ceil(p.getMaxHealth());

        long minutes =
            p.getStatistic(Statistic.PLAY_ONE_MINUTE) / 1200L;

        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;

        String tag = p.isOp() ? "KURUCU" : "OYUNCU";

        String[] lines = {
            ChatColor.GRAY + "----------------",
            ChatColor.YELLOW + "Oyuncu: " + ChatColor.WHITE + p.getName(),
            ChatColor.RED + "❤ Can: " + health + "/" + maxHealth,
            ChatColor.GREEN + "Para: " + formatMoney(getMoney(p)),
            ChatColor.RED + "Ölüm: " +
                p.getStatistic(Statistic.DEATHS),
            ChatColor.DARK_RED + "Öldürme: " +
                p.getStatistic(Statistic.PLAYER_KILLS),
            ChatColor.AQUA + "Level: " + p.getLevel(),
            ChatColor.LIGHT_PURPLE + "Oynama: " +
                hours + "s " + remainingMinutes + "d",
            ChatColor.GREEN + "Online: " +
                Bukkit.getOnlinePlayers().size(),
            ChatColor.GOLD + "TAG: " + tag,
            ChatColor.GRAY + "----------------",
            ChatColor.BLUE + "Discord:",
            ChatColor.WHITE + "discord.gg/HxqTfrJmG",
            ChatColor.AQUA + "MC IP:",
            ChatColor.WHITE + "realms.gg/yrL_qBfaL_kvkx8"
        };

        for (int i = 0; i < lines.length; i++) {
            obj.getScore(lines[i]).setScore(lines.length - i);
        }

        p.setScoreboard(board);
    }

    @Override
    public void onDisable() {
        saveMoney();
    }
}
