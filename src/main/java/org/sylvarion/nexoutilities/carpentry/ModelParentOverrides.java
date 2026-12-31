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
import java.util.function.UnaryOperator;

record ModelParentOverrides(List<Model> models) {
    static ModelParentOverrides prepare(ResourcePack pack, List<CarpentryBlockModels.Target> targets, Key template) {
        return prepare(pack, targets, template, UnaryOperator.identity());
    }

    static ModelParentOverrides prepare(ResourcePack pack, List<CarpentryBlockModels.Target> targets, Key template,
                                        UnaryOperator<Model> prepareTextures) {
        if (template.value().isEmpty()) throw new IllegalArgumentException("parent_model has an empty path");
        var changedModels = new HashSet<Key>();
        for (var target : targets) {
            if (!changedModels.add(target.model())) {
                throw new IllegalArgumentException("multiple states use model " + target.model());
            }
        }

        var replacements = new ArrayList<Model>(targets.size());
        for (var target : targets) {
            Model generated = pack.model(target.model());
            if (generated == null || !target.originalParent().equals(generated.parent())) {
                throw new IllegalArgumentException("expected model " + target.model()
                        + " with parent " + target.originalParent());
            }
            generated = prepareTextures.apply(generated);
            Key parent = CarpentryBlockModels.append(template, target.templateSuffix());
            validateTemplate(pack, generated, parent, changedModels);
            // Child elements take precedence over geometry inherited from the template.
            replacements.add(generated.toBuilder().parent(parent).elements(List.of()).build());
        }
        return new ModelParentOverrides(List.copyOf(replacements));
    }

    void apply(ResourcePack pack) {
        models.forEach(pack::model);
    }

    private static void validateTemplate(ResourcePack pack, Model generated, Key parent, Set<Key> changedModels) {
        Map<String, ModelTexture> textures = new HashMap<>();
        collectTextures(generated, textures);
        Set<Key> visited = new HashSet<>();
        Model geometry = null;
        for (Key key = parent; key != null;) {
            if (!visited.add(key)) throw new IllegalArgumentException("cyclic template inheritance at " + key);
            if (changedModels.contains(key)) throw new IllegalArgumentException("template inherits from overridden model " + key);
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
}
