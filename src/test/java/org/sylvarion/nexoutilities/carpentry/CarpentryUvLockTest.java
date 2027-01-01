package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.blockstate.BlockState;
import team.unnamed.creative.blockstate.Condition;
import team.unnamed.creative.blockstate.MultiVariant;
import team.unnamed.creative.blockstate.Selector;
import team.unnamed.creative.blockstate.Variant;
import team.unnamed.creative.model.Model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CarpentryUvLockTest {
    private static final Key STAIRS = Key.key("waxed_cut_copper_stairs");
    private static final Key MODEL = Key.key("test:block/stair");
    private static final Key OTHER = Key.key("block/cut_copper_stairs");

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void changesOnlyUvLockAcrossAllFacingsHalvesAndShapes(boolean enabled) throws Exception {
        var pack = ResourcePack.resourcePack();
        var item = new YamlConfiguration();
        item.loadFromString("Pack:\n  parent_model: block/stairs\n  uvlock: " + enabled);

        var variants = new LinkedHashMap<String, MultiVariant>();
        var models = Map.of("straight", MODEL, "inner_left", Key.key("test:block/stair_inner"),
                "inner_right", Key.key("test:block/stair_inner"), "outer_left", Key.key("test:block/stair_outer"),
                "outer_right", Key.key("test:block/stair_outer"));
        var rotations = Map.of("east", 0, "south", 90, "west", 180, "north", 270);
        for (var facing : rotations.entrySet()) {
            for (String half : List.of("bottom", "top")) {
                for (var shape : models.entrySet()) {
                    String key = "facing=" + facing.getKey() + ",half=" + half + ",shape=" + shape.getKey();
                    variants.put(key, MultiVariant.of(Variant.builder().model(shape.getValue())
                            .x(half.equals("top") ? 180 : 0).y(facing.getValue())
                            .uvLock(facing.getValue() != 0).weight(2).build()));
                }
            }
        }
        var unrelated = MultiVariant.of(Variant.builder().model(OTHER).uvLock(!enabled).build());
        variants.put("unrelated", unrelated);
        pack.blockState(BlockState.of(STAIRS, variants));
        var vanilla = BlockState.of(Key.key("cut_copper_stairs"), Map.of("", unrelated));
        pack.blockState(vanilla);
        var model = Model.model().key(MODEL).parent(Key.key("block/stairs")).build();
        pack.model(model);

        CarpentryUvLock.apply(pack, STAIRS, Set.copyOf(models.values()), CarpentryUvLock.configuredValue(item));

        var result = pack.blockState(STAIRS).variants();
        assertEquals(variants.keySet(), result.keySet());
        variants.forEach((key, originals) -> {
            if (key.equals("unrelated")) {
                assertSame(unrelated.variants().getFirst(), result.get(key).variants().getFirst());
            } else {
                assertEquals(originals.variants().getFirst().toBuilder().uvLock(enabled).build(),
                        result.get(key).variants().getFirst());
            }
        });
        assertSame(vanilla, pack.blockState(vanilla.key()));
        assertSame(model, pack.model(MODEL));
    }

    @Test
    void supportsWeightedMultipartAndKeepsCustomParent() {
        var pack = ResourcePack.resourcePack();
        var target = Variant.builder().model(MODEL).uvLock(true).weight(3).y(90).build();
        var unrelated = Variant.builder().model(OTHER).uvLock(true).weight(2).build();
        var condition = Condition.match("north", "true");
        pack.blockState(BlockState.of(STAIRS, Selector.of(condition, MultiVariant.of(target, unrelated))));
        var model = Model.model().key(MODEL).parent(Key.key("test:block/template")).build();
        pack.model(model);

        CarpentryUvLock.apply(pack, STAIRS, Set.of(MODEL), false);

        var selector = pack.blockState(STAIRS).multipart().getFirst();
        assertSame(condition, selector.condition());
        assertEquals(List.of(target.toBuilder().uvLock(false).build(), unrelated), selector.variant().variants());
        assertSame(model, pack.model(MODEL));
    }

    @Test
    void distinguishesOmittedAndMalformedSettings() throws Exception {
        var item = new YamlConfiguration();
        item.loadFromString("Pack:\n  parent_model: block/stairs");
        assertNull(CarpentryUvLock.configuredValue(item));
        item.set("Pack.uvlock", "false");
        assertThrows(IllegalArgumentException.class, () -> CarpentryUvLock.configuredValue(item));
    }
}
