package org.sylvarion.nexoutilities.launchpad;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LaunchPadTest {
    @Test
    void simulatesVerticalAndCombinedFlight() {
        assertFlight(5, 0);
        assertFlight(5, 10);
        assertFlight(0.5, 2);
    }

    private static void assertFlight(double height, double distance) {
        var launch = LaunchVelocity.calculate(height, distance);
        double y = 0;
        double apex = 0;
        double x = 0;
        double vy = launch.vertical();
        double vx = launch.horizontal();
        do {
            double fraction = y + vy < 0 ? -y / vy : 1;
            x += vx * fraction;
            y += vy;
            apex = Math.max(apex, y);
            vy = (vy - 0.08) * 0.98;
            vx *= 0.91;
        } while (y > 0);
        assertEquals(height, apex, 1e-8);
        assertEquals(distance, x, 1e-8);
    }

    @Test
    void horizontalOnlyUsesGroundDragAndHasNoLift() {
        var launch = LaunchVelocity.calculate(0, 5);
        assertEquals(0, launch.vertical());
        assertEquals(5 * (1 - 0.6 * 0.91), launch.horizontal(), 1e-8);
    }

    @Test
    void appliesCardinalAndDiagonalYaw() {
        var launch = LaunchVelocity.calculate(0, 3);
        var directions = LaunchPadOptions.Direction.values();
        double[] x = {-Math.sqrt(0.5), Math.sqrt(0.5), 0, 1, 0, -1};
        double[] z = {Math.sqrt(0.5), Math.sqrt(0.5), -1, 0, 1, 0};
        for (int i = 0; i < directions.length; i++) {
            var vector = launch.atYaw(directions[i].yaw(45, -45));
            assertEquals(x[i] * launch.horizontal(), vector.getX(), 1e-8);
            assertEquals(z[i] * launch.horizontal(), vector.getZ(), 1e-8);
        }
    }

    @Test
    void validatesDistancesAndSpeed() {
        assertThrows(IllegalArgumentException.class, () -> LaunchVelocity.calculate(0, 0));
        assertThrows(IllegalArgumentException.class, () -> LaunchVelocity.calculate(Double.NaN, 5));
        assertThrows(IllegalArgumentException.class, () -> LaunchVelocity.calculate(5, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> LaunchVelocity.calculate(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> LaunchVelocity.calculate(200, 0));
        assertThrows(IllegalArgumentException.class, () -> LaunchVelocity.calculate(0, 10));
    }

    @Test
    void defaultsAndOptionalFields() throws Exception {
        var config = new YamlConfiguration();
        var defaults = LaunchPadOptions.read(config);
        assertEquals(LaunchVelocity.calculate(5, 10), defaults.velocity());
        assertEquals(LaunchPadOptions.Direction.FURNITURE, defaults.direction());
        assertEquals(LaunchPadOptions.Activation.STEP_ON, defaults.activation());
        assertEquals(20, defaults.cooldown());
        assertTrue(defaults.preventFallDamage());
        assertFalse(defaults.preserveVelocity());
        assertEquals("", defaults.permission());
        assertEquals("", defaults.sound());
        assertEquals("", defaults.animation());

        config.loadFromString("""
                activation: RIGHT_CLICK
                cooldown: 0
                prevent_fall_damage: false
                preserve_velocity: true
                permission: test.use
                launch_sound:
                  sound: my.custom.launchsound
                animation: launch
                """);
        var options = LaunchPadOptions.read(config);
        assertEquals(LaunchPadOptions.Activation.RIGHT_CLICK, options.activation());
        assertEquals(0, options.cooldown());
        assertFalse(options.preventFallDamage());
        assertTrue(options.preserveVelocity());
        assertEquals("test.use", options.permission());
        assertEquals("minecraft:my.custom.launchsound", options.sound());
        assertEquals(1, options.volume());
        assertEquals(1, options.pitch());
        assertEquals("launch", options.animation());
    }

    @Test
    void checksStepModesAndRejectsInvalidSettings() throws Exception {
        assertTrue(LaunchPadOptions.Activation.STEP_ON.acceptsStep(false));
        assertTrue(LaunchPadOptions.Activation.STEP_ON.acceptsStep(true));
        assertFalse(LaunchPadOptions.Activation.SNEAK_STEP_ON.acceptsStep(false));
        assertTrue(LaunchPadOptions.Activation.SNEAK_STEP_ON.acceptsStep(true));
        assertFalse(LaunchPadOptions.Activation.RIGHT_CLICK.acceptsStep(true));
        var config = new YamlConfiguration();
        for (String yaml : new String[] {"cooldown: 1.5", "cooldown: -1", "activation: WALK",
                "direction: UP", "preserve_velocity: 1", "vertical_distance: .inf",
                "launch_sound: 'minecraft:foo'", "launch_sound: {sound: 'invalid key'}",
                "launch_sound: {sound: 'minecraft:foo', pitch: 3}"}) {
            config.loadFromString(yaml);
            assertThrows(IllegalArgumentException.class, () -> LaunchPadOptions.read(config), yaml);
        }
    }
}
