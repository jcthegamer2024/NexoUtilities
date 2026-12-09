package org.sylvarion.nexoutilities;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

final class ModuleConfig {
    static final String DIRECTIONAL_BLOCKS = "modules.directional-blocks.enabled";
    private static final String STRING_BLOCK_MODULE = "modules.string-block-breaking-speed";
    static final String STRING_BLOCK_BREAKING_SPEED = STRING_BLOCK_MODULE + ".enabled";
    private static final String JADE_NEXO_MODULE = "modules.jade-nexo-bridge";
    static final String JADE_NEXO_BRIDGE = JADE_NEXO_MODULE + ".enabled";

    private ModuleConfig() {}

    static YamlConfiguration readToggles(Path file) throws IOException, InvalidConfigurationException {
        var config = new YamlConfiguration();
        config.load(file.toFile());
        checkSection(config, "modules");
        for (String toggle : List.of(DIRECTIONAL_BLOCKS, STRING_BLOCK_BREAKING_SPEED, JADE_NEXO_BRIDGE)) {
            checkSection(config, toggle.substring(0, toggle.lastIndexOf('.')));
            if (config.isSet(toggle) && !config.isBoolean(toggle)) {
                throw new InvalidConfigurationException(toggle + " must be true or false");
            }
        }
        return config;
    }

    static boolean addMissingToggles(Path file) throws IOException, InvalidConfigurationException {
        var config = new YamlConfiguration();
        config.load(file.toFile());
        boolean breakingSpeedMissing = !config.isSet(STRING_BLOCK_BREAKING_SPEED);
        boolean jadeNexoMissing = !config.isSet(JADE_NEXO_BRIDGE);
        if (!breakingSpeedMissing && !jadeNexoMissing) return false;

        checkSection(config, "modules");
        if (breakingSpeedMissing) {
            checkSection(config, STRING_BLOCK_MODULE);
            addToggle(config, STRING_BLOCK_BREAKING_SPEED,
                    "Enables Nexo's hardness and preferred-tool settings on STRINGBLOCK items.");
        }
        if (jadeNexoMissing) {
            checkSection(config, JADE_NEXO_MODULE);
            addToggle(config, JADE_NEXO_BRIDGE, "Supplies Nexo block names and icons to the JadeNexo Fabric add-on.");
        }

        Path temporary = Files.createTempFile(file.getParent(), "config-", ".tmp");
        try {
            config.save(temporary.toFile());
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return true;
    }

    private static void checkSection(YamlConfiguration config, String path) throws InvalidConfigurationException {
        if (config.isSet(path) && !config.isConfigurationSection(path)) {
            throw new InvalidConfigurationException(path + " must be a YAML section");
        }
    }

    private static void addToggle(YamlConfiguration config, String path, String comment) {
        config.set(path, false);
        config.setComments(path, List.of(comment));
    }
}
