package org.sylvarion.nexoutilities;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.java.JavaPlugin;
import org.sylvarion.nexoutilities.allocations.BlockAllocationsCommand;
import org.sylvarion.nexoutilities.bettermodel.BetterModelFurniture;
import org.sylvarion.nexoutilities.breaking.BlockMiningSpeed;
import org.sylvarion.nexoutilities.carpentry.CarpentryModelOverrides;
import org.sylvarion.nexoutilities.directional.DirectionalBlocks;
import org.sylvarion.nexoutilities.furniture.FurnitureBlockHitboxes;
import org.sylvarion.nexoutilities.jadenexo.JadeNexoBridge;
import org.sylvarion.nexoutilities.launchpad.LaunchPads;

import java.io.IOException;
import java.util.logging.Level;

public final class NexoUtilities extends JavaPlugin {
    private BlockMiningSpeed blockMiningSpeed;
    private JadeNexoBridge jadeNexoBridge;
    private DirectionalBlocks directionalBlocks;
    private BetterModelFurniture betterModelFurniture;
    private CarpentryModelOverrides carpentryModelOverrides;
    private FurnitureBlockHitboxes furnitureBlockHitboxes;
    private LaunchPads launchPads;

    @Override
    public void onEnable() {
        new Metrics(this, 35495);
        saveDefaultConfig();
        try {
            if (ModuleConfig.addMissingToggles(getDataFolder().toPath().resolve("config.yml"))) {
                reloadConfig();
            }
        } catch (IOException | InvalidConfigurationException exception) {
            getLogger().log(Level.WARNING, "Could not add missing module toggles to config.yml", exception);
        }
        try {
            var directional = new DirectionalBlocks(this);
            directional.setEnabled(getConfig().getBoolean(ModuleConfig.DIRECTIONAL_BLOCKS));
            directional.start();
            directionalBlocks = directional;
        } catch (Exception | LinkageError exception) {
            getLogger().log(Level.SEVERE, "Could not initialize directional block module", exception);
        }
        furnitureBlockHitboxes = new FurnitureBlockHitboxes(this);
        getServer().getPluginManager().registerEvents(furnitureBlockHitboxes, this);
        blockMiningSpeed = new BlockMiningSpeed(this, furnitureBlockHitboxes::miningSpeed);
        blockMiningSpeed.start(this);
        applyModules(getConfig());
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register("nexoutils", "View Nexo block allocations or reload NexoUtilities",
                        new BlockAllocationsCommand(this, this::reloadModules)));
    }

    private void reloadModules(CommandSender sender) {
        try {
            var config = ModuleConfig.readToggles(getDataFolder().toPath().resolve("config.yml"));
            boolean carpentryWasActive = carpentryModelOverrides != null;
            boolean prepareDirectional = applyModules(config);
            sender.sendMessage(Component.text("NexoUtilities configuration reloaded.", NamedTextColor.GREEN));
            if (prepareDirectional) {
                sender.sendMessage(Component.text("Run /nexo reload all to prepare directional variants and update the pack.",
                        NamedTextColor.YELLOW));
            }
            if (carpentryWasActive != (carpentryModelOverrides != null)) {
                sender.sendMessage(Component.text("Run /nexo reload all to regenerate the Carpentry models.",
                        NamedTextColor.YELLOW));
            }
        } catch (IOException | InvalidConfigurationException | RuntimeException | LinkageError exception) {
            getLogger().log(Level.WARNING, "Could not reload NexoUtilities configuration", exception);
            sender.sendMessage(Component.text("Could not reload NexoUtilities configuration. Check the server log.",
                    NamedTextColor.RED));
        }
    }

    private boolean applyModules(ConfigurationSection config) {
        furnitureBlockHitboxes.configure(config.getBoolean(ModuleConfig.SLAB_HITBOXES),
                config.getBoolean(ModuleConfig.AUTO_INJECT_PACK, true));
        blockMiningSpeed.setStringBlocksEnabled(config.getBoolean(ModuleConfig.STRING_BLOCK_BREAKING_SPEED));
        boolean bridge = config.getBoolean(ModuleConfig.JADE_NEXO_BRIDGE);
        if (bridge && jadeNexoBridge == null) {
            jadeNexoBridge = new JadeNexoBridge(this);
            try {
                jadeNexoBridge.start();
            } catch (RuntimeException | LinkageError exception) {
                stopBridge();
                throw exception;
            }
        } else if (!bridge) {
            stopBridge();
        }
        applyBetterModel(config.getBoolean(ModuleConfig.BETTERMODEL_FURNITURE));
        applyCarpentry(config.getBoolean(ModuleConfig.CARPENTRY_MODEL_OVERRIDES));
        if (config.getBoolean(ModuleConfig.LAUNCH_PADS)) {
            if (launchPads == null) {
                var pads = new LaunchPads(this, furnitureBlockHitboxes::slabOwner, (base, animation) -> {
                    if (betterModelFurniture != null) betterModelFurniture.playAnimation(base, animation);
                });
                pads.start();
                launchPads = pads;
            }
        } else {
            stopLaunchPads();
        }
        return directionalBlocks != null && directionalBlocks.setEnabled(config.getBoolean(ModuleConfig.DIRECTIONAL_BLOCKS));
    }

    private void applyCarpentry(boolean enabled) {
        carpentryModelOverrides = CarpentryModelOverrides.update(this, carpentryModelOverrides, enabled);
    }

    private void applyBetterModel(boolean enabled) {
        if (!enabled) {
            stopBetterModel();
        } else if (betterModelFurniture == null) {
            if (!getServer().getPluginManager().isPluginEnabled("BetterModel")) {
                getLogger().warning("BetterModel furniture is enabled in config but BetterModel is unavailable.");
                return;
            }
            try {
                betterModelFurniture = new BetterModelFurniture(this);
                betterModelFurniture.start();
            } catch (RuntimeException | LinkageError exception) {
                stopBetterModel();
                getLogger().log(Level.WARNING, "Could not enable BetterModel furniture", exception);
            }
        }
    }

    @Override
    public void onDisable() {
        applyCarpentry(false);
        stopLaunchPads();
        stopBetterModel();
        stopBridge();
        if (blockMiningSpeed != null) blockMiningSpeed.stop();
    }

    private void stopLaunchPads() {
        if (launchPads != null) {
            launchPads.stop();
            launchPads = null;
        }
    }

    private void stopBetterModel() {
        if (betterModelFurniture != null) {
            betterModelFurniture.stop();
            betterModelFurniture = null;
        }
    }

    private void stopBridge() {
        if (jadeNexoBridge != null) {
            jadeNexoBridge.stop();
            jadeNexoBridge = null;
        }
    }

}
