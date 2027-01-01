package com.jqshuv.deathban;

import com.jqshuv.deathban.config.BanSettings;
import com.jqshuv.deathban.listeners.DeathListener;
import com.jqshuv.deathban.utils.Scheduler;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

public final class DeathBan extends JavaPlugin {

    private static DeathBan INSTANCE;
    private FileConfiguration customConfig;
    private boolean debugEnabled;

    @Override
    public void onEnable() {
        INSTANCE = this;
        if (!createCustomConfig()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        BanSettings settings = BanSettings.load(customConfig, getLogger()::warning);
        debugEnabled = settings.debug();
        getLogger().info("DeathBan v" + getDescription().getVersion() + " enabling...");
        if (Scheduler.isFolia()) {
            getLogger().info("Folia detected; using region-aware schedulers.");
        } else {
            getLogger().info("Using Paper schedulers for delayed ban and player tasks.");
        }
        this.getServer().getPluginManager().registerEvents(new DeathListener(settings), this);
    }

    @Override
    public void onDisable() {
        INSTANCE = null;
    }

    private boolean createCustomConfig() {
        File customConfigFile = new File(getDataFolder(), "config.yml");
        if (!customConfigFile.exists()) {
            if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
                getLogger().severe("Could not create the plugin data folder.");
                return false;
            }
            try {
                saveResource("config.yml", false);
            } catch (RuntimeException e) {
                getLogger().severe("Could not create config.yml: " + e.getMessage());
                return false;
            }
        }

        customConfig = new YamlConfiguration();
        try {
            customConfig.load(customConfigFile);
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().severe("Could not load config.yml: " + e.getMessage());
            return false;
        }
        return true;
    }

    public static DeathBan getInstance() {
        return INSTANCE;
    }

    public static void debug(String message) {
        if (INSTANCE != null && INSTANCE.debugEnabled) {
            INSTANCE.getLogger().info("[DEBUG] " + message);
        }
    }
}
