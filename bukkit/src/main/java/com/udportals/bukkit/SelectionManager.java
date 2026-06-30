package com.udportals.bukkit;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class SelectionManager {
    private final Map<UUID, Selection> selections = new HashMap<>();

    void setFirst(UUID uuid, Location location) {
        selections.computeIfAbsent(uuid, ignored -> new Selection()).first = blockLocation(location);
    }

    void setSecond(UUID uuid, Location location) {
        selections.computeIfAbsent(uuid, ignored -> new Selection()).second = blockLocation(location);
    }

    private Location blockLocation(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    Optional<Selection> complete(UUID uuid) {
        Selection selection = selections.get(uuid);
        if (selection == null || selection.first == null || selection.second == null) {
            return Optional.empty();
        }
        return Optional.of(selection);
    }

    static final class Selection {
        private Location first;
        private Location second;

        Location first() {
            return first;
        }

        Location second() {
            return second;
        }
    }
}
