package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.blockstate.BlockState;
import team.unnamed.creative.blockstate.MultiVariant;
import team.unnamed.creative.blockstate.Selector;

import java.util.LinkedHashMap;
import java.util.Set;

final class CarpentryUvLock {
    private CarpentryUvLock() {}

    static Boolean configuredValue(ConfigurationSection item) {
        Object value = item == null ? null : item.get("Pack.uvlock");
        if (value == null) return null;
        if (value instanceof Boolean enabled) return enabled;
        throw new IllegalArgumentException("Pack.uvlock must be true or false");
    }

    static void apply(ResourcePack pack, Key stateKey, Set<Key> models, boolean enabled) {
        BlockState state = pack.blockState(stateKey);
        if (state == null) throw new IllegalArgumentException("missing blockstate " + stateKey);

        var variants = new LinkedHashMap<String, MultiVariant>();
        state.variants().forEach((condition, variant) ->
                variants.put(condition, withUvLock(variant, models, enabled)));
        var multipart = state.multipart().stream()
                .map(selector -> Selector.of(selector.condition(), withUvLock(selector.variant(), models, enabled)))
                .toList();
        pack.blockState(BlockState.of(stateKey, variants, multipart));
    }

    private static MultiVariant withUvLock(MultiVariant variant, Set<Key> models, boolean enabled) {
        return MultiVariant.of(variant.variants().stream().map(model ->
                models.contains(model.model()) && model.uvLock() != enabled
                        ? model.toBuilder().uvLock(enabled).build() : model).toList());
    }
}
