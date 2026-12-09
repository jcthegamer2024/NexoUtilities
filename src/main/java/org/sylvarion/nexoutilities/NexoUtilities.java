package org.sylvarion.nexoutilities;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bstats.bukkit.Metrics;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.logging.Level;

public final class NexoUtilities extends JavaPlugin {
    private StringBlockBreakingSpeed stringBlockBreakingSpeed;

    @Override
    public void onEnable() {
        new Metrics(this, 35495);
        saveDefaultConfig();
        try {
            if (ModuleConfig.addStringBlockBreakingSpeed(getDataFolder().toPath().resolve("config.yml"))) {
                reloadConfig();
            }
        } catch (IOException | InvalidConfigurationException exception) {
            getLogger().log(Level.WARNING, "Could not add the string block breaking speed toggle to config.yml", exception);
        }
        try {
            new DirectionalBlocks(this).start();
        } catch (Exception | LinkageError exception) {
            getLogger().log(Level.SEVERE, "Could not initialize directional block module", exception);
        }
        if (getConfig().getBoolean(ModuleConfig.STRING_BLOCK_BREAKING_SPEED)) {
            stringBlockBreakingSpeed = new StringBlockBreakingSpeed(this);
            stringBlockBreakingSpeed.start(this);
        }
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register("nexoutils", "View Nexo custom block slot usage", new BlockAllocationsCommand(this)));
    }

    @Override
    public void onDisable() {
        if (stringBlockBreakingSpeed != null) stringBlockBreakingSpeed.stop();
    }
}
