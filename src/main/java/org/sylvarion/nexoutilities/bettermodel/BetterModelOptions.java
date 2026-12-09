package org.sylvarion.nexoutilities.bettermodel;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.regex.Pattern;

record BetterModelOptions(String model, String animation, int lerpIn, int lerpOut, float speed, boolean force) {
    private static final Pattern DURATION = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(ms|t|s|m|h|d)?",
            Pattern.CASE_INSENSITIVE);

    static BetterModelOptions read(String type, ConfigurationSection section, String baseModel) {
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "BETTERMODEL" -> new BetterModelOptions(required(section, "blueprint"), null, 0, 0, 1, true);
            case "ANIMATION" -> animation(baseModel, section);
            case "BETTERMODEL_ANIM" -> animation(required(section, "blueprint"), section);
            default -> throw new IllegalArgumentException("Unknown bettermodel_type: " + type);
        };
    }

    private static BetterModelOptions animation(String model, ConfigurationSection section) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("An ANIMATION state needs a bettermodel_id on the furniture");
        }
        float speed = (float) section.getDouble("speed", 1);
        if (!Float.isFinite(speed) || speed <= 0) throw new IllegalArgumentException("speed must be positive and finite");
        return new BetterModelOptions(model, required(section, "animation"),
                ticks(section.getString("lerp_in", "0t")), ticks(section.getString("lerp_out", "0t")),
                speed, section.getBoolean("force", true));
    }

    private static String required(ConfigurationSection section, String key) {
        String value = section.getString(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + key);
        return value;
    }

    private static int ticks(String input) {
        var match = DURATION.matcher(input.trim());
        if (!match.matches()) throw new IllegalArgumentException("Invalid animation duration: " + input);
        String unit = match.group(2);
        double multiplier = switch (unit == null ? "t" : unit.toLowerCase(Locale.ROOT)) {
            case "ms" -> 0.02;
            case "s" -> 20;
            case "m" -> 1200;
            case "h" -> 72000;
            case "d" -> 1728000;
            default -> 1;
        };
        double ticks = Double.parseDouble(match.group(1)) * multiplier;
        if (ticks > Integer.MAX_VALUE) throw new IllegalArgumentException("Animation duration is too large: " + input);
        return (int) Math.round(ticks);
    }
}
