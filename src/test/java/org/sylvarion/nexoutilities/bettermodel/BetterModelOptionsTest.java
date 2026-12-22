package org.sylvarion.nexoutilities.bettermodel;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BetterModelOptionsTest {
    @Test
    void resolvesSwapsAndAnimationOnlyAgainstTheExpectedBlueprint() {
        var state = new YamlConfiguration();
        state.set("blueprint", "broken_terminal");
        state.set("animation", "sparks");

        assertEquals(new BetterModelOptions("broken_terminal", null, 0, 0, 1, true),
                BetterModelOptions.read("BETTERMODEL", state, "terminal"));
        assertEquals(new BetterModelOptions("terminal", "sparks", 0, 0, 1, true),
                BetterModelOptions.read("ANIMATION", state, "terminal"));
    }

    @Test
    void readsBlendTimesSpeedAndForceForACombinedState() {
        var state = new YamlConfiguration();
        state.set("blueprint", "broken_terminal");
        state.set("animation", "sparks");
        state.set("lerp_in", "5t");
        state.set("lerp_out", "1.5s");
        state.set("speed", 1.5);
        state.set("force", false);

        assertEquals(new BetterModelOptions("broken_terminal", "sparks", 5, 30, 1.5f, false),
                BetterModelOptions.read("bettermodel_anim", state, null));
    }

    @Test
    void rejectsMissingBlueprintAndInvalidAnimationOptions() {
        var state = new YamlConfiguration();
        state.set("animation", "spark");
        assertThrows(IllegalArgumentException.class, () -> BetterModelOptions.read("BETTERMODEL", state, null));
        assertThrows(IllegalArgumentException.class, () -> BetterModelOptions.read("ANIMATION", state, null));
        state.set("lerp_out", "-1s");
        assertThrows(IllegalArgumentException.class, () -> BetterModelOptions.read("ANIMATION", state, "terminal"));
    }

    @Test
    void preservesLegacyBlendAndPlaybackDefaults() {
        var state = new YamlConfiguration();
        state.set("animation", "idle");
        assertEquals(new BetterModelOptions("terminal", "idle", 0, 0, 1, true),
                BetterModelOptions.read("ANIMATION", state, "terminal"));

        state.set("lerp_in", "75ms");
        state.set("lerp_out", "5");
        assertEquals(new BetterModelOptions("terminal", "idle", 2, 5, 1, true),
                BetterModelOptions.read("ANIMATION", state, "terminal"));
    }
}
