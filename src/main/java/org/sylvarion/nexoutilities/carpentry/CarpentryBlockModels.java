package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.model.Model;

import java.util.ArrayList;
import java.util.List;

enum CarpentryBlockModels {
    BARS("custom_bars"),
    STAIR("custom_stair", variant("", "stairs"), variant("_inner", "inner_stairs"), variant("_outer", "outer_stairs")),
    SLAB("custom_slab", variant("", "slab"), variant("_top", "slab_top"), variant("_double", "cube_all")),
    DOOR("custom_door",
            door("_bottom_left"), door("_bottom_left_open"), door("_bottom_right"), door("_bottom_right_open"),
            door("_top_left"), door("_top_left_open"), door("_top_right"), door("_top_right_open")),
    TRAPDOOR("custom_trapdoor", trapdoor("_bottom"), trapdoor("_top"), trapdoor("_open")),
    LANTERN("custom_lantern"),
    CHAIN("custom_chain"),
    GRATE("custom_grate"),
    ROD("custom_rod");

    private static final Key CUBE_ALL = Key.key("block/cube_all");
    private static final List<String> CUBE_FACES = List.of("down", "up", "north", "east", "south", "west");
    private final String factory;
    private final List<Variant> variants;

    CarpentryBlockModels(String factory, Variant... variants) {
        this.factory = factory;
        this.variants = List.of(variants);
    }

    String factory() {
        return factory;
    }

    boolean supportsOverride() {
        return this == BARS || !variants.isEmpty();
    }

    ModelParentOverrides prepare(ResourcePack pack, List<Target> targets, Key template) {
        return ModelParentOverrides.prepare(pack, targets, template, this::preserveInheritedTextures);
    }

    private Model preserveInheritedTextures(Model model) {
        var textures = model.textures();
        var variables = textures.variables();
        if (this == DOOR && textures.particle() == null && !variables.containsKey("particle")) {
            // Each vanilla door half inherits its particle texture from that half.
            String half = model.parent().value().startsWith("block/door_bottom_") ? "bottom" : "top";
            var particle = variables.get(half);
            if (particle != null) {
                return model.toBuilder().textures(textures.toBuilder().particle(particle).build()).build();
            }
        }
        if (this == SLAB && CUBE_ALL.equals(model.parent())) {
            // Preserve the face bindings inherited through cube_all by double slabs.
            var all = variables.get("all");
            if (all != null) {
                var updated = textures.toBuilder();
                for (String face : CUBE_FACES) {
                    if (!variables.containsKey(face)) updated.addVariable(face, all);
                }
                if (textures.particle() == null && !variables.containsKey("particle")) updated.particle(all);
                return model.toBuilder().textures(updated.build()).build();
            }
        }
        return model;
    }

    List<Target> targets(Key source) {
        if (this == BARS) return BarsModelOverrides.targets(source);
        Key base = switch (this) {
            case STAIR, SLAB, DOOR, TRAPDOOR ->
                    Key.key(source.namespace(), "block/" + source.value().substring(source.value().indexOf('/') + 1));
            default -> source;
        };

        var targets = new ArrayList<Target>(variants.size());
        for (Variant variant : variants) {
            String suffix = variant.suffix();
            Key model = append(base, suffix);
            if (this == SLAB && suffix.equals("_double")) {
                // Carpentry replaces "slab" in the resource location for the stacked state.
                model = Key.key(base.asString().replace("slab", "double_slab"));
            }
            targets.add(new Target(model, suffix, variant.originalParent()));
        }
        return targets;
    }

    static Key append(Key key, String suffix) {
        return Key.key(key.namespace(), key.value() + suffix);
    }

    private static Variant variant(String suffix, String vanillaParent) {
        return new Variant(suffix, Key.key("block/" + vanillaParent));
    }

    private static Variant door(String suffix) {
        return variant(suffix, "door" + suffix);
    }

    private static Variant trapdoor(String suffix) {
        return variant(suffix, "template_orientable_trapdoor" + suffix);
    }

    private record Variant(String suffix, Key originalParent) {}

    record Target(Key model, String templateSuffix, Key originalParent) {}
}
