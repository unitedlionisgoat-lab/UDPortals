package com.udportals.common;

import java.util.Objects;

public final class Portal {
    private final String id;
    private final Cuboid cuboid;
    private final PortalAction action;

    public Portal(String id, Cuboid cuboid, PortalAction action) {
        this.id = normalizeId(id);
        this.cuboid = Objects.requireNonNull(cuboid, "cuboid");
        this.action = Objects.requireNonNull(action, "action");
    }

    public String id() {
        return id;
    }

    public Cuboid cuboid() {
        return cuboid;
    }

    public PortalAction action() {
        return action;
    }

    public boolean contains(String world, int x, int y, int z) {
        return cuboid.contains(world, x, y, z);
    }

    public static String normalizeId(String raw) {
        String id = Objects.requireNonNull(raw, "id").trim().toLowerCase();
        if (!id.matches("[a-z0-9_-]{1,32}")) {
            throw new IllegalArgumentException("Portal id must be 1-32 chars: a-z, 0-9, _ or -");
        }
        return id;
    }
}
