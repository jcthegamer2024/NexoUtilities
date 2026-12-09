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
    private static final String STRING_BLOCK_MODULE = "modules.string-block-breaking-speed";
    static final String STRING_BLOCK_BREAKING_SPEED = STRING_BLOCK_MODULE + ".enabled";

    private ModuleConfig() {}

    static boolean addStringBlockBreakingSpeed(Path file) throws IOException, InvalidConfigurationException {
        var config = new YamlConfiguration();
        config.load(file.toFile());
        if (config.isSet(STRING_BLOCK_BREAKING_SPEED)) return false;

        for (String path : List.of("modules", STRING_BLOCK_MODULE)) {
            if (config.isSet(path) && !config.isConfigurationSection(path)) {
                throw new InvalidConfigurationException(path + " must be a YAML section");
            }
        }

        config.set(STRING_BLOCK_BREAKING_SPEED, false);
        config.setComments(STRING_BLOCK_BREAKING_SPEED,
                List.of("Enables Nexo's hardness and preferred-tool settings on STRINGBLOCK items."));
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
}
