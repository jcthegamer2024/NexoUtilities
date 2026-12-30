package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.model.Model;
import team.unnamed.creative.model.ModelTexture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

record BarsModelOverrides(List<Model> models) {
    private static final Key VANILLA_TEMPLATE = Key.key("minecraft", "block/template_bars");
    private static final List<String> SUFFIXES = List.of("_side", "_side_alt", "_cap", "_cap_alt", "_post", "_post_ends");

    static BarsModelOverrides prepare(ResourcePack pack, Key model, Key template) {
        if (template.value().isEmpty()) throw new IllegalArgumentException("parent_model has an empty path");
        var replacements = new ArrayList<Model>(SUFFIXES.size());
        for (String suffix : SUFFIXES) {
            Key modelKey = suffix(model, suffix);
            Model generated = pack.model(modelKey);
            if (generated == null || !suffix(VANILLA_TEMPLATE, suffix).equals(generated.parent())) {
                throw new IllegalArgumentException("expected generated model " + modelKey + " with its vanilla bars parent");
            }
            Key parent = suffix(template, suffix);
            validateTemplate(pack, generated, parent);
            // An explicit elements list on the generated child takes precedence over its parent's geometry.
            replacements.add(generated.toBuilder().parent(parent).elements(List.of()).build());
        }
        return new BarsModelOverrides(List.copyOf(replacements));
    }

    void apply(ResourcePack pack) {
        models.forEach(pack::model);
    }

    static void repairItemParent(ResourcePack pack, Key itemModel, Key template) {
        if (itemModel == null || pack.model(template) != null) return;
        Model item = pack.model(itemModel);
        if (item == null || !template.equals(item.parent())) return;
        var textures = item.textures();
        ModelTexture bars = textures.variables().get("bars");
        if (textures.layers().isEmpty() && bars != null) {
            textures = textures.toBuilder().addLayer(bars).build();
        }
        pack.model(item.toBuilder().parent(Model.ITEM_GENERATED).textures(textures).build());
    }

    static void bindNativeTextures(ResourcePack pack, Key model) {
        // Nexo emits layer0 for Pack.texture with a custom parent, even though
        // Carpentry repoints the connected models to parents that use bars and edge.
        for (String suffix : SUFFIXES) {
            Model generated = pack.model(suffix(model, suffix));
            if (generated == null || !suffix(VANILLA_TEMPLATE, suffix).equals(generated.parent())) continue;
            var textures = generated.textures();
            var variables = textures.variables();
            ModelTexture bars = variables.get("bars");
            if (bars == null && !textures.layers().isEmpty()) bars = textures.layers().getFirst();
            if (bars == null) continue;
            var updated = textures.toBuilder().addVariable("bars", bars);
            if (!variables.containsKey("edge")) updated.addVariable("edge", bars);
            pack.model(generated.toBuilder().textures(updated.build()).build());
        }
    }

    private static void validateTemplate(ResourcePack pack, Model generated, Key parent) {
        Map<String, ModelTexture> textures = new HashMap<>();
        collectTextures(generated, textures);
        Set<Key> visited = new HashSet<>();
        visited.add(generated.key());
        Model geometry = null;
        for (Key key = parent; key != null;) {
            if (!visited.add(key)) throw new IllegalArgumentException("cyclic template inheritance at " + key);
            Model template = pack.model(key);
            if (template == null) throw new IllegalArgumentException("missing template model " + key);
            if (geometry == null && !template.elements().isEmpty()) geometry = template;
            collectTextures(template, textures);
            key = template.parent();
        }
        if (geometry == null) throw new IllegalArgumentException("template has no elements: " + parent);
        for (var element : geometry.elements()) {
            if (element.faces().isEmpty()) throw new IllegalArgumentException("template element has no faces: " + parent);
            for (var face : element.faces().values()) {
                if (!resolvesTexture(face.texture(), textures)) {
                    throw new IllegalArgumentException("unresolved template texture " + face.texture() + " in " + parent);
                }
            }
        }
    }

    private static void collectTextures(Model model, Map<String, ModelTexture> textures) {
        var source = model.textures();
        source.variables().forEach(textures::putIfAbsent);
        if (source.particle() != null) textures.putIfAbsent("particle", source.particle());
        for (int index = 0; index < source.layers().size(); index++) {
            textures.putIfAbsent("layer" + index, source.layers().get(index));
        }
    }

    private static boolean resolvesTexture(String texture, Map<String, ModelTexture> textures) {
        Set<String> visited = new HashSet<>();
        while (texture.startsWith("#")) {
            String variable = texture.substring(1);
            ModelTexture value = textures.get(variable);
            if (value == null || !visited.add(variable)) return false;
            if (value.key() != null) return true;
            texture = value.reference();
            if (!texture.startsWith("#")) texture = "#" + texture;
        }
        return !texture.isEmpty() && Key.parseable(texture);
    }

    private static Key suffix(Key key, String suffix) {
        return Key.key(key.namespace(), key.value() + suffix);
    }
}
