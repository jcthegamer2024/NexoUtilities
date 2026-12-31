package org.sylvarion.nexoutilities.carpentry;

import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.base.CubeFace;
import team.unnamed.creative.model.Element;
import team.unnamed.creative.model.ElementFace;
import team.unnamed.creative.model.Model;
import team.unnamed.creative.model.ModelTexture;
import team.unnamed.creative.model.ModelTextures;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BarsModelOverridesTest {
    private static final Key BLOCK = Key.key("nexo:block/bars");
    private static final Key TEMPLATE = Key.key("test:block/template");
    private static final List<String> SUFFIXES = List.of("_side", "_side_alt", "_cap", "_cap_alt", "_post", "_post_ends");
    private final ResourcePack pack = ResourcePack.resourcePack();
    private final ModelTextures textures = ModelTextures.builder()
            .addVariable("bars", ModelTexture.ofKey(Key.key("test:block/pattern"))).build();

    @BeforeEach
    void populatePack() {
        for (String suffix : SUFFIXES) {
            pack.model(Model.model().key(key(BLOCK, suffix))
                    .parent(Key.key("block/template_bars" + suffix)).textures(textures)
                    .addElement(element("#bars")).build());
            pack.model(Model.model().key(key(TEMPLATE, suffix)).addElement(element("#bars")).build());
        }
    }

    @Test
    void replacesSixModelsInPlaceAndKeepsTheirTextures() {
        var unrelated = Model.model().key(Key.key("test:block/other_side")).build();
        pack.model(unrelated);

        BarsModelOverrides.prepare(pack, BLOCK, TEMPLATE).apply(pack);

        for (String suffix : SUFFIXES) {
            Model model = pack.model(key(BLOCK, suffix));
            assertEquals(key(TEMPLATE, suffix), model.parent());
            assertEquals(textures, model.textures());
            assertTrue(model.elements().isEmpty());
        }
        assertSame(unrelated, pack.model(unrelated.key()));
    }

    @Test
    void missingLastTemplateLeavesAllSixModelsIntact() {
        pack.removeModel(key(TEMPLATE, "_post_ends"));
        assertThrows(IllegalArgumentException.class, () -> BarsModelOverrides.prepare(pack, BLOCK, TEMPLATE));
        for (String suffix : SUFFIXES) {
            assertEquals(Key.key("block/template_bars" + suffix), pack.model(key(BLOCK, suffix)).parent());
        }
    }

    @Test
    void rejectsInvalidGeometryAndMissingTextureBindings() {
        Key side = key(TEMPLATE, "_side");
        pack.model(Model.model().key(side).build());
        assertThrows(IllegalArgumentException.class, () -> BarsModelOverrides.prepare(pack, BLOCK, TEMPLATE));

        pack.model(Model.model().key(side).addElement(element("#missing")).build());
        assertThrows(IllegalArgumentException.class, () -> BarsModelOverrides.prepare(pack, BLOCK, TEMPLATE));
    }

    @Test
    void acceptsInheritedGeometryAndRejectsParentCycles() {
        Key side = key(TEMPLATE, "_side");
        Key base = Key.key("test:block/base");
        pack.model(Model.model().key(side).parent(base).build());
        pack.model(Model.model().key(base).addElement(element("#bars")).build());
        assertDoesNotThrow(() -> BarsModelOverrides.prepare(pack, BLOCK, TEMPLATE));

        pack.model(pack.model(base).toBuilder().parent(side).build());
        assertThrows(IllegalArgumentException.class, () -> BarsModelOverrides.prepare(pack, BLOCK, TEMPLATE));
    }

    @Test
    void nativeParentReusesLayerZeroAndPreservesAnExplicitEdgeTexture() {
        var layer = ModelTexture.ofKey(Key.key("test:block/railing"));
        var edge = ModelTexture.ofKey(Key.key("test:block/edge"));
        for (String suffix : SUFFIXES) {
            Key key = key(BLOCK, suffix);
            var bindings = ModelTextures.builder().addLayer(layer);
            if (suffix.equals("_side")) bindings.addVariable("edge", edge);
            pack.model(pack.model(key).toBuilder().textures(bindings.build()).build());
        }

        BarsModelOverrides.prepareNative(pack, BLOCK, TEMPLATE, null).apply(pack);

        for (String suffix : SUFFIXES) {
            var bindings = pack.model(key(BLOCK, suffix)).textures();
            assertEquals(List.of(layer), bindings.layers());
            assertEquals(layer, bindings.variables().get("bars"));
            assertEquals(suffix.equals("_side") ? edge : layer, bindings.variables().get("edge"));
        }
    }

    @Test
    void nativeParentUsesFlatItemWhenOnlySuffixedTemplatesExist() {
        pack.model(Model.model().key(BLOCK).parent(TEMPLATE).textures(textures).build());
        BarsModelOverrides.prepareNative(pack, BLOCK, TEMPLATE, BLOCK).apply(pack);
        assertEquals(Model.ITEM_GENERATED, pack.model(BLOCK).parent());
        assertEquals(List.of(textures.variables().get("bars")), pack.model(BLOCK).textures().layers());
    }

    @Test
    void nativeParentPreservesAnExistingInventoryTemplate() {
        pack.model(Model.model().key(TEMPLATE).addElement(element("#bars")).build());
        pack.model(Model.model().key(BLOCK).parent(TEMPLATE).textures(textures).build());
        BarsModelOverrides.prepareNative(pack, BLOCK, TEMPLATE, BLOCK).apply(pack);
        assertEquals(TEMPLATE, pack.model(BLOCK).parent());
    }

    @Test
    void invalidNativeTemplateLeavesItemAndBindingsUnchanged() {
        var item = Model.model().key(BLOCK).parent(TEMPLATE).textures(textures).build();
        pack.model(item);
        var original = pack.model(key(BLOCK, "_side"));
        pack.removeModel(key(TEMPLATE, "_post_ends"));

        assertThrows(IllegalArgumentException.class,
                () -> BarsModelOverrides.prepareNative(pack, BLOCK, TEMPLATE, BLOCK));
        assertSame(item, pack.model(BLOCK));
        assertSame(original, pack.model(original.key()));
    }

    private static Element element(String texture) {
        return Element.element().from(7, 0, 7).to(9, 16, 9)
                .addFace(CubeFace.NORTH, ElementFace.face().texture(texture).build()).build();
    }

    private static Key key(Key prefix, String suffix) {
        return Key.key(prefix.namespace(), prefix.value() + suffix);
    }
}
