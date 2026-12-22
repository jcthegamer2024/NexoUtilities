package org.sylvarion.nexoutilities.launchpad;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;

record LaunchPadOptions(LaunchVelocity velocity, Direction direction, Activation activation,
                        int cooldown, boolean preventFallDamage, boolean preserveVelocity, String permission,
                        String sound, float volume, float pitch, String animation) {
    enum Direction {
        FURNITURE, PLAYER, NORTH, EAST, SOUTH, WEST;

        float yaw(float furniture, float player) {
            return switch (this) {
                case FURNITURE -> furniture;
                case PLAYER -> player;
                case NORTH -> 180;
                case EAST -> -90;
                case SOUTH -> 0;
                case WEST -> 90;
            };
        }
    }

    enum Activation {
        STEP_ON, RIGHT_CLICK, SNEAK_STEP_ON;

        boolean acceptsStep(boolean sneaking) {
            return this == STEP_ON || (this == SNEAK_STEP_ON && sneaking);
        }
    }

    static LaunchPadOptions read(ConfigurationSection config) {
        var velocity = LaunchVelocity.calculate(number(config, "vertical_distance", 5),
                number(config, "horizontal_distance", 10));
        var direction = choice(config, "direction", Direction.FURNITURE);
        var activation = choice(config, "activation", Activation.STEP_ON);
        double cooldown = number(config, "cooldown", 20);
        if (cooldown < 0 || cooldown > Integer.MAX_VALUE || cooldown != Math.rint(cooldown)) {
            throw new IllegalArgumentException("cooldown must be a non-negative integer in ticks");
        }
        var soundConfig = config.getConfigurationSection("launch_sound");
        String sound = "";
        float volume = 1;
        float pitch = 1;
        if (config.contains("launch_sound")) {
            if (soundConfig == null) throw new IllegalArgumentException("launch_sound must be a section");
            var key = NamespacedKey.fromString(string(soundConfig, "sound", ""));
            if (key == null) throw new IllegalArgumentException("launch_sound.sound must be a valid resource key");
            sound = key.toString();
            double configuredVolume = number(soundConfig, "volume", 1);
            double configuredPitch = number(soundConfig, "pitch", 1);
            if (configuredVolume < 0 || configuredVolume > Float.MAX_VALUE
                    || configuredPitch < 0.5 || configuredPitch > 2) {
                throw new IllegalArgumentException("launch_sound requires non-negative volume and pitch between 0.5 and 2");
            }
            volume = (float) configuredVolume;
            pitch = (float) configuredPitch;
        }
        return new LaunchPadOptions(velocity, direction, activation, (int) cooldown,
                bool(config, "prevent_fall_damage", true), bool(config, "preserve_velocity", false),
                string(config, "permission", ""), sound, volume, pitch, string(config, "animation", ""));
    }

    private static double number(ConfigurationSection section, String key, double fallback) {
        if (!section.contains(key)) return fallback;
        if (section.get(key) instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }
        throw new IllegalArgumentException(section.getCurrentPath() + "." + key + " must be a finite number");
    }

    private static String string(ConfigurationSection section, String key, String fallback) {
        if (!section.contains(key)) return fallback;
        if (section.get(key) instanceof String value) return value.strip();
        throw new IllegalArgumentException(key + " must be a string");
    }

    private static boolean bool(ConfigurationSection section, String key, boolean fallback) {
        if (!section.contains(key)) return fallback;
        if (section.isBoolean(key)) return section.getBoolean(key);
        throw new IllegalArgumentException(key + " must be true or false");
    }

    private static <E extends Enum<E>> E choice(ConfigurationSection config, String key, E fallback) {
        String value = string(config, key, fallback.name()).toUpperCase(Locale.ROOT);
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("unsupported " + key + ": " + value);
        }
    }
}
