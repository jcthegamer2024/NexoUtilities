package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.model.Model;
import team.unnamed.creative.model.ModelTexture;

import java.util.ArrayList;
import java.util.List;

import static org.sylvarion.nexoutilities.carpentry.CarpentryBlockModels.append;

final class BarsModelOverrides {
    private static final Key VANILLA_TEMPLATE = Key.key("minecraft", "block/template_bars");
    private static final List<String> SUFFIXES = List.of("_side", "_side_alt", "_cap", "_cap_alt", "_post", "_post_ends");

    private BarsModelOverrides() {}

    static List<CarpentryBlockModels.Target> targets(Key model) {
        return SUFFIXES.stream().map(suffix -> new CarpentryBlockModels.Target(
                append(model, suffix), suffix, append(VANILLA_TEMPLATE, suffix))).toList();
    }

    static ModelParentOverrides prepare(ResourcePack pack, Key model, Key template) {
        return ModelParentOverrides.prepare(pack, targets(model), template);
    }

    static ModelParentOverrides prepareNative(ResourcePack pack, Key model, Key template, Key itemModel) {
        var replacements = new ArrayList<>(ModelParentOverrides.prepare(
                pack, targets(model), template, BarsModelOverrides::bindNativeTextures).models());
        Model item = repairItemParent(pack, itemModel, template);
        if (item != null) replacements.add(item);
        return new ModelParentOverrides(List.copyOf(replacements));
    }

    private static Model repairItemParent(ResourcePack pack, Key itemModel, Key template) {
        if (itemModel == null || pack.model(template) != null) return null;
        Model item = pack.model(itemModel);
        if (item == null || !template.equals(item.parent())) return null;
        var textures = item.textures();
        ModelTexture bars = textures.variables().get("bars");
        if (textures.layers().isEmpty() && bars != null) {
            textures = textures.toBuilder().addLayer(bars).build();
        }
        return item.toBuilder().parent(Model.ITEM_GENERATED).textures(textures).build();
    }

    private static Model bindNativeTextures(Model generated) {
        // Nexo emits layer0 for Pack.texture with a custom parent, even though
        // Carpentry repoints the connected models to parents that use bars and edge.
        var textures = generated.textures();
        var variables = textures.variables();
        ModelTexture bars = variables.get("bars");
        if (bars == null && !textures.layers().isEmpty()) bars = textures.layers().getFirst();
        if (bars == null) return generated;
        var updated = textures.toBuilder().addVariable("bars", bars);
        if (!variables.containsKey("edge")) updated.addVariable("edge", bars);
        return generated.toBuilder().textures(updated.build()).build();
    }
}
