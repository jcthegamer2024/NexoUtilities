package org.sylvarion.nexoutilities;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ModuleConfigTest {
    @TempDir
    Path directory;

    @Test
    void addsDisabledToggleAndPreservesExistingSettingsAndComments() throws Exception {
        Path file = directory.resolve("config.yml");
        Files.writeString(file, """
                modules:
                  directional-blocks:
                    # Keep directional placement enabled.
                    enabled: true
                  string-block-breaking-speed:
                    custom-setting: keep-me
                custom:
                  - first
                  - second
                """);
        var before = new YamlConfiguration();
        before.load(file.toFile());

        assertTrue(ModuleConfig.addStringBlockBreakingSpeed(file));
        var after = new YamlConfiguration();
        after.load(file.toFile());
        assertEquals(false, after.get(ModuleConfig.STRING_BLOCK_BREAKING_SPEED));
        after.set(ModuleConfig.STRING_BLOCK_BREAKING_SPEED, null);
        assertEquals(before.saveToString(), after.saveToString());
    }

    @Test
    void leavesExistingToggleAndFileContentsAlone() throws Exception {
        Path file = directory.resolve("config.yml");
        String original = "modules: {string-block-breaking-speed: {enabled: true}}\n";
        Files.writeString(file, original);

        assertFalse(ModuleConfig.addStringBlockBreakingSpeed(file));
        assertEquals(original, Files.readString(file));
    }

    @Test
    void leavesIncompatibleModuleSectionAlone() throws Exception {
        Path file = directory.resolve("config.yml");
        String original = "modules: custom-value\n";
        Files.writeString(file, original);

        assertThrows(InvalidConfigurationException.class, () -> ModuleConfig.addStringBlockBreakingSpeed(file));
        assertEquals(original, Files.readString(file));
    }
}
