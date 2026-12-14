package org.sylvarion.nexoutilities.furniture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SlabResourcePackTest {
    @TempDir Path addon;
    @TempDir Path nexo;

    @Test
    void installsOnceAndRemovesOnlyManagedCopies() throws IOException {
        Path target = nexo.resolve("pack/external_packs/nu_resources.zip");
        assertFalse(SlabResourcePack.sync(addon, nexo, false));
        assertFalse(Files.exists(target));
        assertTrue(SlabResourcePack.sync(addon, nexo, true));
        byte[] installed = Files.readAllBytes(target);
        assertFalse(SlabResourcePack.sync(addon, nexo, true));
        assertTrue(SlabResourcePack.sync(addon, nexo, false));
        assertFalse(Files.exists(target));

        Files.write(target, installed);
        assertFalse(SlabResourcePack.sync(addon, nexo, true));
        assertFalse(SlabResourcePack.sync(addon, nexo, false));
        assertArrayEquals(installed, Files.readAllBytes(target));
    }

    @Test
    void preservesManuallyEditedPack() throws IOException {
        Path target = nexo.resolve("pack/external_packs/nu_resources.zip");
        SlabResourcePack.sync(addon, nexo, true);
        Files.writeString(target, "custom");
        assertThrows(IOException.class, () -> SlabResourcePack.sync(addon, nexo, true));
        assertFalse(SlabResourcePack.sync(addon, nexo, false));
        assertEquals("custom", Files.readString(target));
    }
}
