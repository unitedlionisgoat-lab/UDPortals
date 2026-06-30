package com.udportals.bukkit;

import com.udportals.common.Portal;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class PortalListener implements Listener {
    private final UDPortalsPlugin plugin;
    private final PortalRepository repository;
    private final PortalExecutor executor;
    private final NamespacedKey wandKey;
    private final SelectionManager selectionManager;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    PortalListener(UDPortalsPlugin plugin, PortalRepository repository, PortalExecutor executor,
                   NamespacedKey wandKey, SelectionManager selectionManager) {
        this.plugin = plugin;
        this.repository = repository;
        this.executor = executor;
        this.wandKey = wandKey;
        this.selectionManager = selectionManager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !isWand(event.getItem())) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("udportals.admin")) {
            return;
        }
        if (event.getClickedBlock() == null) {
            return;
        }

        Action action = event.getAction();
        if (action == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            selectionManager.setFirst(player.getUniqueId(), event.getClickedBlock().getLocation());
            msg(player, "pos1", event.getClickedBlock().getLocation());
        } else if (action == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            selectionManager.setSecond(player.getUniqueId(), event.getClickedBlock().getLocation());
            msg(player, "pos2", event.getClickedBlock().getLocation());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        Location from = event.getFrom();
        if (to == null || to.getWorld() == null || sameBlock(from, to)) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("udportals.use")) {
            return;
        }

        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (until > now) {
            return;
        }

        String world = to.getWorld().getName();
        int x = to.getBlockX();
        int y = to.getBlockY();
        int z = to.getBlockZ();
        for (Portal portal : repository.all()) {
            if (portal.contains(world, x, y, z)) {
                cooldowns.put(player.getUniqueId(), now + plugin.getConfig().getLong("cooldown-millis", 1500L));
                executor.execute(player, portal);
                return;
            }
        }
    }

    private boolean isWand(ItemStack item) {
        return item != null
                && item.getType() == Material.BLAZE_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }

    private boolean sameBlock(Location from, Location to) {
        return from.getWorld() == to.getWorld()
                && from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ();
    }

    private void msg(Player player, String key, Location location) {
        String raw = plugin.getConfig().getString("messages." + key, "");
        raw = raw.replace("%x%", Integer.toString(location.getBlockX()))
                .replace("%y%", Integer.toString(location.getBlockY()))
                .replace("%z%", Integer.toString(location.getBlockZ()));
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("messages.prefix", "") + raw));
    }
}
