package com.udportals.bukkit;

import com.udportals.common.Cuboid;
import com.udportals.common.Portal;
import com.udportals.common.PortalAction;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class PortalCommand implements CommandExecutor, TabCompleter {
    private final UDPortalsPlugin plugin;
    private final PortalRepository repository;
    private final SelectionManager selections;
    private final NamespacedKey wandKey;

    PortalCommand(UDPortalsPlugin plugin, PortalRepository repository, SelectionManager selections, NamespacedKey wandKey) {
        this.plugin = plugin;
        this.repository = repository;
        this.selections = selections;
        this.wandKey = wandKey;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("udportals.admin")) {
            message(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            message(sender, "usage");
            return true;
        }

        try {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "wand" -> giveWand(sender);
                case "create" -> create(sender, args);
                case "remove", "delete" -> remove(sender, args);
                case "list" -> list(sender);
                case "reload" -> reload(sender);
                default -> message(sender, "usage");
            }
        } catch (IllegalArgumentException ex) {
            sender.sendMessage(color(prefix() + "&c" + ex.getMessage()));
        }
        return true;
    }

    private void giveWand(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use the portal wand.");
            return;
        }
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(plugin.getConfig().getString("messages.wand-name", "&dUDPortals Wand")));
        meta.setLore(List.of(color("&7Left click first corner"), color("&7Right click opposite corner")));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        player.getInventory().addItem(item);
        player.sendMessage(color(prefix() + "&aPortal wand added to your inventory."));
    }

    private void create(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can create portals from wand selections.");
            return;
        }
        if (args.length < 4) {
            message(sender, "usage");
            return;
        }
        SelectionManager.Selection selection = selections.complete(player.getUniqueId()).orElseThrow(() ->
                new IllegalArgumentException(stripColor(plugin.getConfig().getString("messages.need-selection"))));
        Location first = selection.first();
        Location second = selection.second();
        if (first.getWorld() == null || second.getWorld() == null || !first.getWorld().equals(second.getWorld())) {
            message(sender, "different-worlds");
            return;
        }

        PortalAction action = parseAction(args);
        Cuboid cuboid = new Cuboid(first.getWorld().getName(),
                first.getBlockX(), first.getBlockY(), first.getBlockZ(),
                second.getBlockX(), second.getBlockY(), second.getBlockZ());
        Portal portal = new Portal(args[1], cuboid, action);
        repository.put(portal);
        message(sender, "portal-created", "%id%", portal.id());
    }

    private PortalAction parseAction(String[] args) {
        String type = args[2].toLowerCase(Locale.ROOT);
        String value = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        return switch (type) {
            case "world" -> {
                Double x = args.length > 4 ? Double.parseDouble(args[4]) : null;
                Double y = args.length > 5 ? Double.parseDouble(args[5]) : null;
                Double z = args.length > 6 ? Double.parseDouble(args[6]) : null;
                Float yaw = args.length > 7 ? Float.parseFloat(args[7]) : null;
                Float pitch = args.length > 8 ? Float.parseFloat(args[8]) : null;
                yield PortalAction.world(args[3], x, y, z, yaw, pitch);
            }
            case "command" -> PortalAction.command(value);
            case "playercommand", "player_command" -> PortalAction.playerCommand(value);
            case "server" -> PortalAction.server(args[3]);
            default -> throw new IllegalArgumentException("Unknown action type: " + args[2]);
        };
    }

    private void remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            message(sender, "usage");
            return;
        }
        if (repository.remove(args[1])) {
            message(sender, "portal-removed", "%id%", args[1]);
        } else {
            message(sender, "unknown-portal");
        }
    }

    private void list(CommandSender sender) {
        if (repository.all().isEmpty()) {
            sender.sendMessage(color(prefix() + "&7No portals created yet."));
            return;
        }
        sender.sendMessage(color(prefix() + "&ePortals:"));
        for (Portal portal : repository.all()) {
            sender.sendMessage(color("&8- &f" + portal.id() + " &7(" + portal.action().type() + ": " + portal.action().value() + ")"));
        }
    }

    private void reload(CommandSender sender) {
        plugin.reloadAll();
        message(sender, "reloaded");
    }

    private void message(CommandSender sender, String key, String... replacements) {
        String raw = plugin.getConfig().getString("messages." + key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            raw = raw.replace(replacements[i], replacements[i + 1]);
        }
        sender.sendMessage(color(prefix() + raw));
    }

    private String prefix() {
        return plugin.getConfig().getString("messages.prefix", "");
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private String stripColor(String text) {
        return ChatColor.stripColor(color(text == null ? "" : text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("udportals.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return filter(List.of("wand", "create", "remove", "list", "reload"), args[0]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("create")) {
            return filter(List.of("world", "command", "playercommand", "server"), args[2]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("delete"))) {
            return filter(repository.all().stream().map(Portal::id).toList(), args[1]);
        }
        return Collections.emptyList();
    }

    private List<String> filter(List<String> values, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(value);
            }
        }
        return matches;
    }
}
