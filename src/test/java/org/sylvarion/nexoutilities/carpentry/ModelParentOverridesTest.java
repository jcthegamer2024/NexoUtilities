package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.base.CubeFace;
import team.unnamed.creative.blockstate.BlockState;
import team.unnamed.creative.blockstate.MultiVariant;
import team.unnamed.creative.blockstate.Variant;
import team.unnamed.creative.model.Element;
import team.unnamed.creative.model.ElementFace;
import team.unnamed.creative.model.Model;
import team.unnamed.creative.model.ModelTexture;
import team.unnamed.creative.model.ModelTextures;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ModelParentOverridesTest {
    private static final Key TEMPLATE = Key.key("test:block/template");

    static Stream<Fixture> types() {
        return Stream.of(
                new Fixture(CarpentryBlockModels.STAIR, "item/oak/stair", "block/oak/stair",
                        List.of("", "_inner", "_outer"), List.of("stairs", "inner_stairs", "outer_stairs"),
                        List.of("bottom", "side", "top")),
                new Fixture(CarpentryBlockModels.SLAB, "item/oak/slab", "block/oak/slab",
                        List.of("", "_top", "_double"), List.of("slab", "slab_top", "cube_all"),
                        List.of("bottom", "side", "top")),
                new Fixture(CarpentryBlockModels.DOOR, "item/oak/door", "block/oak/door",
                        List.of("_bottom_left", "_bottom_left_open", "_bottom_right", "_bottom_right_open",
                                "_top_left", "_top_left_open", "_top_right", "_top_right_open"),
                        List.of("door_bottom_left", "door_bottom_left_open", "door_bottom_right",
                                "door_bottom_right_open", "door_top_left", "door_top_left_open",
                                "door_top_right", "door_top_right_open"), List.of("bottom", "top")),
                new Fixture(CarpentryBlockModels.TRAPDOOR, "item/oak/trapdoor", "block/oak/trapdoor",
                        List.of("_bottom", "_top", "_open"), List.of("template_orientable_trapdoor_bottom",
                                "template_orientable_trapdoor_top", "template_orientable_trapdoor_open"),
                        List.of("texture")));
    }

    @ParameterizedTest
    @MethodSource("types")
    void replacesGeneratedModelsWithoutChangingTexturesOrBlockstates(Fixture fixture) {
        ResourcePack pack = fixture.pack();
        Key stateKey = Key.key("test:block_state");
        var variant = Variant.builder().model(fixture.modelKey(0)).x(180).y(90).uvLock(true).build();
        var state = BlockState.of(stateKey, Map.of("test=value", MultiVariant.of(variant)));
        pack.blockState(state);
        var unrelated = Model.model().key(Key.key("test:item/unconfigured")).build();
        pack.model(unrelated);

        var originals = fixture.models(pack);
        fixture.type().prepare(pack, fixture.targets(), TEMPLATE).apply(pack);

        for (int i = 0; i < originals.size(); i++) {
            Model model = pack.model(fixture.modelKey(i));
            assertEquals(fixture.templateKey(i), model.parent());
            var originalTextures = originals.get(i).textures();
            originalTextures.variables().forEach((name, texture) ->
                    assertEquals(texture, model.textures().variables().get(name)));
            if (fixture.type() == CarpentryBlockModels.DOOR) {
                String half = fixture.suffixes().get(i).startsWith("_bottom") ? "bottom" : "top";
                assertEquals(originalTextures.variables().get(half), model.textures().particle());
            } else if (fixture.suffixes().get(i).equals("_double")) {
                var all = originalTextures.variables().get("all");
                assertEquals(all, model.textures().particle());
                for (String face : List.of("down", "up", "north", "east", "south", "west")) {
                    assertEquals(all, model.textures().variables().get(face));
                }
            } else {
                assertEquals(originalTextures, model.textures());
            }
            assertTrue(model.elements().isEmpty());
        }
        assertSame(state, pack.blockState(stateKey));
        assertSame(unrelated, pack.model(unrelated.key()));
    }

    @ParameterizedTest
    @MethodSource("types")
    void missingOrInvalidLastTemplateLeavesAllModelsUnchanged(Fixture fixture) {
        ResourcePack pack = fixture.pack();
        var originals = fixture.models(pack);
        Key last = fixture.templateKey(originals.size() - 1);
        pack.removeModel(last);

        assertThrows(IllegalArgumentException.class,
                () -> fixture.type().prepare(pack, fixture.targets(), TEMPLATE));
        assertEquals(originals, fixture.models(pack));

        pack.model(Model.model().key(last).addElement(element("#missing")).build());
        assertThrows(IllegalArgumentException.class,
                () -> fixture.type().prepare(pack, fixture.targets(), TEMPLATE));
        assertEquals(originals, fixture.models(pack));
    }

    @Test
    void doesNotOverrideTypesWithNativeCustomModels() {
        for (var type : List.of(CarpentryBlockModels.CHAIN, CarpentryBlockModels.GRATE,
                CarpentryBlockModels.ROD, CarpentryBlockModels.LANTERN)) {
            assertFalse(type.supportsOverride());
        }
    }

    @Test
    void refusesSlabsWhoseBottomAndDoubleShareAModel() {
        var pack = ResourcePack.resourcePack();
        var targets = CarpentryBlockModels.SLAB.targets(Key.key("test:item/tile"));

        assertThrows(IllegalArgumentException.class, () -> ModelParentOverrides.prepare(pack, targets, TEMPLATE));
    }

    private static Element element(String... textures) {
        var element = Element.element().from(0, 0, 0).to(16, 8, 16);
        for (int i = 0; i < textures.length; i++) {
            element.addFace(CubeFace.values()[i], ElementFace.face().texture(textures[i]).build());
        }
        return element.build();
    }

    private record Fixture(CarpentryBlockModels type, String source, String generatedBase, List<String> suffixes,
                           List<String> vanillaParents, List<String> variables) {
        Key modelKey(int index) {
            String suffix = suffixes.get(index);
            String path = suffix.equals("_double") ? "block/oak/double_slab" : generatedBase + suffix;
            return Key.key("test", path);
        }

        Key templateKey(int index) {
            return Key.key(TEMPLATE.namespace(), TEMPLATE.value() + suffixes.get(index));
        }

        List<CarpentryBlockModels.Target> targets() {
            return type.targets(Key.key("test", source));
        }

        List<Model> models(ResourcePack pack) {
            return IntStream.range(0, suffixes.size())
                    .mapToObj(i -> pack.model(modelKey(i))).toList();
        }

        ResourcePack pack() {
            var pack = ResourcePack.resourcePack();
            for (int i = 0; i < suffixes.size(); i++) {
                var bindings = ModelTextures.builder();
                List<String> names = suffixes.get(i).equals("_double") ? List.of("all") : variables;
                names.forEach(name -> bindings.addVariable(name, ModelTexture.ofKey(Key.key("test:block/" + name))));
                var geometry = element(names.stream().map("#"::concat).toArray(String[]::new));
                pack.model(Model.model().key(modelKey(i)).parent(Key.key("block/" + vanillaParents.get(i)))
                        .textures(bindings.build()).addElement(geometry).build());
                pack.model(Model.model().key(templateKey(i)).addElement(geometry).build());
            }
            return pack;
        }

        @Override
        public String toString() {
            return type.name();
        }
    }
}
