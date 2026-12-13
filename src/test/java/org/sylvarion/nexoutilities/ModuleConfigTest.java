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

        assertTrue(ModuleConfig.addMissingToggles(file));
        var after = new YamlConfiguration();
        after.load(file.toFile());
        assertEquals(false, after.get(ModuleConfig.STRING_BLOCK_BREAKING_SPEED));
        assertEquals(false, after.get(ModuleConfig.JADE_NEXO_BRIDGE));
        assertEquals(false, after.get(ModuleConfig.BETTERMODEL_FURNITURE));
        assertEquals(false, after.get(ModuleConfig.FURNITURE_BLOCK_HITBOXES));
        after.set(ModuleConfig.STRING_BLOCK_BREAKING_SPEED, null);
        after.set("modules.jade-nexo-bridge", null);
        after.set("modules.bettermodel-furniture", null);
        after.set("modules.furniture-block-hitboxes", null);
        assertEquals(before.saveToString(), after.saveToString());
    }

    @Test
    void leavesExistingToggleAndFileContentsAlone() throws Exception {
        Path file = directory.resolve("config.yml");
        String original = """
                modules:
                  string-block-breaking-speed: {enabled: true}
                  jade-nexo-bridge: {enabled: true}
                  bettermodel-furniture: {enabled: true}
                  furniture-block-hitboxes: {enabled: true}
                """;
        Files.writeString(file, original);

        assertFalse(ModuleConfig.addMissingToggles(file));
        assertEquals(original, Files.readString(file));
    }

    @Test
    void leavesIncompatibleModuleSectionAlone() throws Exception {
        Path file = directory.resolve("config.yml");
        String original = "modules: custom-value\n";
        Files.writeString(file, original);

        assertThrows(InvalidConfigurationException.class, () -> ModuleConfig.addMissingToggles(file));
        assertEquals(original, Files.readString(file));
    }

    @Test
    void reloadRejectsNonBooleanToggles() throws Exception {
        Path file = directory.resolve("config.yml");
        Files.writeString(file, "modules: {jade-nexo-bridge: {enabled: invalid}}\n");

        assertThrows(InvalidConfigurationException.class, () -> ModuleConfig.readToggles(file));
    }
}
