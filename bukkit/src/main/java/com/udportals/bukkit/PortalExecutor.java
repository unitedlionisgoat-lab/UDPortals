package com.udportals.bukkit;

import com.udportals.common.Portal;
import com.udportals.common.PortalAction;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;

final class PortalExecutor {
    private final UDPortalsPlugin plugin;
    private final boolean folia;

    PortalExecutor(UDPortalsPlugin plugin) {
        this.plugin = plugin;
        this.folia = classExists("io.papermc.paper.threadedregions.RegionizedServer");
    }

    void execute(Player player, Portal portal) {
        PortalAction action = portal.action();
        switch (action.type()) {
            case WORLD -> teleport(player, action);
            case COMMAND -> dispatchConsole(player, action.value());
            case PLAYER_COMMAND -> runPlayerCommand(player, action.value());
            case SERVER -> sendToServer(player, action.value());
        }
    }

    private void teleport(Player player, PortalAction action) {
        World world = Bukkit.getWorld(action.value());
        if (world == null) {
            plugin.getLogger().warning("Portal target world does not exist: " + action.value());
            return;
        }
        Location current = player.getLocation();
        Location target = new Location(
                world,
                action.x() == null ? current.getX() : action.x(),
                action.y() == null ? current.getY() : action.y(),
                action.z() == null ? current.getZ() : action.z(),
                action.yaw() == null ? current.getYaw() : action.yaw(),
                action.pitch() == null ? current.getPitch() : action.pitch()
        );
        runAtEntity(player, () -> player.teleport(target));
    }

    private void dispatchConsole(Player player, String command) {
        runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), placeholders(command, player)));
    }

    private void runPlayerCommand(Player player, String command) {
        runAtEntity(player, () -> player.performCommand(placeholders(command, player)));
    }

    private void sendToServer(Player player, String server) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF("connect");
            out.writeUTF(player.getUniqueId().toString());
            out.writeUTF(server);
            player.sendPluginMessage(plugin, UDPortalsPlugin.CHANNEL, bytes.toByteArray());
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not send Velocity connect message: " + ex.getMessage());
        }
    }

    private String placeholders(String command, Player player) {
        return command.replace("%player%", player.getName()).replace("%uuid%", player.getUniqueId().toString());
    }

    private void runAtEntity(Player player, Runnable runnable) {
        if (!folia) {
            Bukkit.getScheduler().runTask(plugin, runnable);
            return;
        }
        try {
            Method schedulerMethod = player.getClass().getMethod("getScheduler");
            Object scheduler = schedulerMethod.invoke(player);
            Method run = scheduler.getClass().getMethod("run", org.bukkit.plugin.Plugin.class, java.util.function.Consumer.class, Runnable.class);
            run.invoke(scheduler, plugin, (java.util.function.Consumer<Object>) ignored -> runnable.run(), null);
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("Folia entity scheduler failed, falling back: " + ex.getMessage());
            runnable.run();
        }
    }

    private void runGlobal(Runnable runnable) {
        if (!folia) {
            Bukkit.getScheduler().runTask(plugin, runnable);
            return;
        }
        try {
            Object globalScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
            Method run = globalScheduler.getClass().getMethod("run", org.bukkit.plugin.Plugin.class, java.util.function.Consumer.class);
            run.invoke(globalScheduler, plugin, (java.util.function.Consumer<Object>) ignored -> runnable.run());
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("Folia global scheduler failed, falling back: " + ex.getMessage());
            runnable.run();
        }
    }

    private boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }
}
