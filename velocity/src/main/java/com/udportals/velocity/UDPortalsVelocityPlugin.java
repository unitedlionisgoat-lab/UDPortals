package com.udportals.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Plugin(
        id = "udportals",
        name = "UDPortals",
        version = "1.0.0",
        description = "Velocity companion for UDPortals server-switch portals.",
        authors = {"UDPortals"}
)
public final class UDPortalsVelocityPlugin {
    private static final ChannelIdentifier CHANNEL = MinecraftChannelIdentifier.from("udportals:main");

    private final ProxyServer proxy;
    private final Logger logger;

    @Inject
    public UDPortalsVelocityPlugin(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        proxy.getChannelRegistrar().register(CHANNEL);
        logger.info("UDPortals Velocity companion enabled.");
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!CHANNEL.equals(event.getIdentifier())) {
            return;
        }
        event.setResult(PluginMessageEvent.ForwardResult.handled());
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()))) {
            String operation = in.readUTF();
            if (!"connect".equalsIgnoreCase(operation)) {
                return;
            }
            UUID playerId = UUID.fromString(in.readUTF());
            String targetServer = in.readUTF();
            connect(playerId, targetServer);
        } catch (IOException | IllegalArgumentException ex) {
            logger.warn("Invalid UDPortals plugin message", ex);
        }
    }

    private void connect(UUID playerId, String serverName) {
        Optional<Player> player = proxy.getPlayer(playerId);
        if (player.isEmpty()) {
            return;
        }
        proxy.getServer(serverName).ifPresentOrElse(
                server -> player.get().createConnectionRequest(server).fireAndForget(),
                () -> logger.warn("UDPortals target server does not exist: {}", serverName)
        );
    }
}
