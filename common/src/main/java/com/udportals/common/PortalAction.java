package com.udportals.common;

import java.util.Locale;
import java.util.Objects;

public final class PortalAction {
    public enum Type {
        WORLD,
        COMMAND,
        PLAYER_COMMAND,
        SERVER
    }

    private final Type type;
    private final String value;
    private final Double x;
    private final Double y;
    private final Double z;
    private final Float yaw;
    private final Float pitch;

    private PortalAction(Type type, String value, Double x, Double y, Double z, Float yaw, Float pitch) {
        this.type = Objects.requireNonNull(type, "type");
        this.value = Objects.requireNonNull(value, "value");
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static PortalAction world(String world, Double x, Double y, Double z, Float yaw, Float pitch) {
        return new PortalAction(Type.WORLD, world, x, y, z, yaw, pitch);
    }

    public static PortalAction command(String command) {
        return new PortalAction(Type.COMMAND, stripSlash(command), null, null, null, null, null);
    }

    public static PortalAction playerCommand(String command) {
        return new PortalAction(Type.PLAYER_COMMAND, stripSlash(command), null, null, null, null, null);
    }

    public static PortalAction server(String server) {
        return new PortalAction(Type.SERVER, server, null, null, null, null, null);
    }

    public Type type() {
        return type;
    }

    public String value() {
        return value;
    }

    public Double x() {
        return x;
    }

    public Double y() {
        return y;
    }

    public Double z() {
        return z;
    }

    public Float yaw() {
        return yaw;
    }

    public Float pitch() {
        return pitch;
    }

    public static Type parseType(String raw) {
        return Type.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    }

    private static String stripSlash(String command) {
        String clean = Objects.requireNonNull(command, "command").trim();
        return clean.startsWith("/") ? clean.substring(1) : clean;
    }
}
