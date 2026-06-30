package com.udportals.bukkit;

import com.udportals.common.Portal;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Optional;

public final class UDPortalsPlugin extends JavaPlugin {
    public static final String CHANNEL = "udportals:main";

    private PortalRepository repository;
    private PortalExecutor portalExecutor;
    private SelectionManager selectionManager;
    private PortalListener portalListener;
    private NamespacedKey wandKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.wandKey = new NamespacedKey(this, "wand");
        this.repository = new PortalRepository(this);
        this.selectionManager = new SelectionManager();
        this.portalExecutor = new PortalExecutor(this);
        this.portalListener = new PortalListener(this, repository, portalExecutor, wandKey, selectionManager);

        repository.load();
        Bukkit.getPluginManager().registerEvents(portalListener, this);
        Bukkit.getMessenger().registerOutgoingPluginChannel(this, CHANNEL);

        PortalCommand command = new PortalCommand(this, repository, selectionManager, wandKey);
        getCommand("portal").setExecutor(command);
        getCommand("portal").setTabCompleter(command);
        getLogger().info("UDPortals enabled with " + repository.all().size() + " portal(s).");
    }

    @Override
    public void onDisable() {
        if (repository != null) {
            repository.save();
        }
    }

    public void reloadAll() {
        reloadConfig();
        repository.load();
    }

    public Collection<Portal> portals() {
        return repository.all();
    }

    public Optional<Portal> portal(String id) {
        return repository.find(id);
    }
}
