package org.sylvarion.nexoutilities.furniture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Objects;

final class SlabResourcePack {
    private static final String NAME = "nu_resources.zip";

    private SlabResourcePack() {}

    static boolean sync(Path addon, Path nexo, boolean enabled) throws IOException {
        Path directory = nexo.resolve("pack/external_packs");
        Path target = directory.resolve(NAME);
        // Keep the installed bytes locally so manual replacements survive a toggle or upgrade.
        Path snapshot = addon.resolve("nu_resources.installed");
        boolean managed = Files.isRegularFile(snapshot, LinkOption.NOFOLLOW_LINKS);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            boolean owned = managed && Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)
                    && Files.mismatch(snapshot, target) == -1;
            if (!owned) {
                if (managed) Files.delete(snapshot);
                if (enabled && (!Files.isRegularFile(target) || !matchesBundle(target))) {
                    throw new IOException("Existing external pack differs from the bundled pack: " + target);
                }
                return false;
            }
            if (enabled && matchesBundle(target)) return false;
            Files.delete(target);
            Files.delete(snapshot);
            if (!enabled) return true;
        } else if (managed) {
            Files.delete(snapshot);
        }
        if (!enabled) return false;

        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, ".nexoutilities-", ".tmp");
        try {
            Files.write(temporary, bundle());
            Files.copy(temporary, snapshot);
            try {
                Files.move(temporary, target);
            } catch (IOException failure) {
                Files.deleteIfExists(snapshot);
                throw failure;
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return true;
    }

    private static boolean matchesBundle(Path file) throws IOException {
        byte[] bytes = bundle();
        return Files.size(file) == bytes.length && java.util.Arrays.equals(bytes, Files.readAllBytes(file));
    }

    private static byte[] bundle() throws IOException {
        try (var stream = SlabResourcePack.class.getResourceAsStream("/" + NAME)) {
            return Objects.requireNonNull(stream, "Missing bundled " + NAME).readAllBytes();
        }
    }
}
