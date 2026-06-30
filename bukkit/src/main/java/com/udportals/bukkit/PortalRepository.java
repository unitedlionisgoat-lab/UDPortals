package com.udportals.bukkit;

import com.udportals.common.Cuboid;
import com.udportals.common.Portal;
import com.udportals.common.PortalAction;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

final class PortalRepository {
    private final UDPortalsPlugin plugin;
    private final Map<String, Portal> portals = new LinkedHashMap<>();

    PortalRepository(UDPortalsPlugin plugin) {
        this.plugin = plugin;
    }

    void load() {
        portals.clear();
        ConfigurationSection root = plugin.getConfig().getConfigurationSection("portals");
        if (root == null) {
            return;
        }

        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            try {
                Cuboid cuboid = new Cuboid(
                        section.getString("world"),
                        section.getInt("min.x"),
                        section.getInt("min.y"),
                        section.getInt("min.z"),
                        section.getInt("max.x"),
                        section.getInt("max.y"),
                        section.getInt("max.z")
                );
                ConfigurationSection actionSection = section.getConfigurationSection("action");
                PortalAction action = readAction(actionSection);
                portals.put(Portal.normalizeId(id), new Portal(id, cuboid, action));
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Skipping invalid portal '" + id + "': " + ex.getMessage());
            }
        }
    }

    void save() {
        plugin.getConfig().set("portals", null);
        for (Portal portal : portals.values()) {
            String path = "portals." + portal.id();
            Cuboid cuboid = portal.cuboid();
            plugin.getConfig().set(path + ".world", cuboid.world());
            plugin.getConfig().set(path + ".min.x", cuboid.minX());
            plugin.getConfig().set(path + ".min.y", cuboid.minY());
            plugin.getConfig().set(path + ".min.z", cuboid.minZ());
            plugin.getConfig().set(path + ".max.x", cuboid.maxX());
            plugin.getConfig().set(path + ".max.y", cuboid.maxY());
            plugin.getConfig().set(path + ".max.z", cuboid.maxZ());
            writeAction(path + ".action", portal.action());
        }
        plugin.saveConfig();
    }

    void put(Portal portal) {
        portals.put(portal.id(), portal);
        save();
    }

    boolean remove(String id) {
        boolean removed = portals.remove(Portal.normalizeId(id)) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    Collection<Portal> all() {
        return portals.values();
    }

    Optional<Portal> find(String id) {
        return Optional.ofNullable(portals.get(Portal.normalizeId(id)));
    }

    private PortalAction readAction(ConfigurationSection section) {
        if (section == null) {
            throw new IllegalArgumentException("Missing action");
        }
        PortalAction.Type type = PortalAction.parseType(section.getString("type", "WORLD"));
        String value = section.getString("value", "");
        return switch (type) {
            case WORLD -> PortalAction.world(
                    value,
                    getNullableDouble(section, "x"),
                    getNullableDouble(section, "y"),
                    getNullableDouble(section, "z"),
                    getNullableFloat(section, "yaw"),
                    getNullableFloat(section, "pitch")
            );
            case COMMAND -> PortalAction.command(value);
            case PLAYER_COMMAND -> PortalAction.playerCommand(value);
            case SERVER -> PortalAction.server(value);
        };
    }

    private void writeAction(String path, PortalAction action) {
        plugin.getConfig().set(path + ".type", action.type().name());
        plugin.getConfig().set(path + ".value", action.value());
        plugin.getConfig().set(path + ".x", action.x());
        plugin.getConfig().set(path + ".y", action.y());
        plugin.getConfig().set(path + ".z", action.z());
        plugin.getConfig().set(path + ".yaw", action.yaw());
        plugin.getConfig().set(path + ".pitch", action.pitch());
    }

    private Double getNullableDouble(ConfigurationSection section, String path) {
        return section.isSet(path) ? section.getDouble(path) : null;
    }

    private Float getNullableFloat(ConfigurationSection section, String path) {
        return section.isSet(path) ? (float) section.getDouble(path) : null;
    }
}
