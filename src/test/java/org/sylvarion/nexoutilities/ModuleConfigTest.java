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
        assertEquals(false, after.get(ModuleConfig.CARPENTRY_MODEL_OVERRIDES));
        assertEquals(false, after.get(ModuleConfig.LAUNCH_PADS));
        assertEquals(false, after.get(ModuleConfig.SLAB_HITBOXES));
        assertEquals(true, after.get(ModuleConfig.AUTO_INJECT_PACK));
        after.set(ModuleConfig.STRING_BLOCK_BREAKING_SPEED, null);
        after.set("modules.jade-nexo-bridge", null);
        after.set("modules.bettermodel-furniture", null);
        after.set("modules.carpentry-model-overrides", null);
        after.set("modules.launch-pads", null);
        after.set("modules.slab_hitboxes", null);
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
                  carpentry-model-overrides: {enabled: true}
                  launch-pads: {enabled: true}
                  slab_hitboxes: {enabled: true, auto_inject_pack: false}
                """;
        Files.writeString(file, original);

        assertFalse(ModuleConfig.addMissingToggles(file));
        assertEquals(original, Files.readString(file));
    }

    @Test
    void migratesExistingHitboxesAndValidatesPackToggle() throws Exception {
        Path file = directory.resolve("config.yml");
        Files.writeString(file, "modules: {furniture-block-hitboxes: {enabled: true}}");
        assertTrue(ModuleConfig.addMissingToggles(file));
        var config = ModuleConfig.readToggles(file);
        assertTrue(config.getBoolean(ModuleConfig.SLAB_HITBOXES));
        assertTrue(config.getBoolean(ModuleConfig.AUTO_INJECT_PACK));
        assertFalse(ModuleConfig.addMissingToggles(file));
        Files.writeString(file, "modules: {slab_hitboxes: {auto_inject_pack: invalid}}");
        assertThrows(InvalidConfigurationException.class, () -> ModuleConfig.readToggles(file));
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
        Files.writeString(file, "modules: {launch-pads: {enabled: invalid}}\n");

        assertThrows(InvalidConfigurationException.class, () -> ModuleConfig.readToggles(file));
    }
}
