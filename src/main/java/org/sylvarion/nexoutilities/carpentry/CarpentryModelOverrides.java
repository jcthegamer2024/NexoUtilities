package org.sylvarion.nexoutilities.carpentry;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.resourcepack.NexoPostPackGenerateEvent;
import com.nexomc.nexo.mechanics.MechanicsManager;
import com.nexomc.nexo.mechanics.custom_block.CustomBlockMechanic;
import com.nexomc.nexo.utils.NexoYamlKt;
import net.kyori.adventure.key.Key;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import team.unnamed.creative.ResourcePack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public final class CarpentryModelOverrides implements Listener {
    private static final String OVERRIDE = "carpentry_model_override";
    private final Logger logger;

    private CarpentryModelOverrides(Logger logger) {
        this.logger = logger;
    }

    public static CarpentryModelOverrides update(Plugin plugin, CarpentryModelOverrides listener, boolean enabled) {
        if (!enabled) {
            if (listener != null) HandlerList.unregisterAll(listener);
            return null;
        }
        if (listener != null) return listener;

        var plugins = plugin.getServer().getPluginManager();
        if (!plugins.isPluginEnabled("Carpentry")) {
            plugin.getLogger().warning("Carpentry model overrides are enabled in config but Carpentry is unavailable.");
            return null;
        }
        var overrides = new CarpentryModelOverrides(plugin.getLogger());
        plugins.registerEvents(overrides, plugin);
        return overrides;
    }

    // Carpentry 1.6.2 adds its generated models at NORMAL in this event.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPackGenerated(NexoPostPackGenerateEvent event) {
        var blocks = new ArrayList<BlockModels>();
        Map<Key, Integer> modelUses = new HashMap<>();
        Map<Key, Integer> blockstateUses = new HashMap<>();
        for (var type : CarpentryBlockModels.values()) {
            var factory = MechanicsManager.INSTANCE.mechanicFactory(type.factory());
            if (factory == null) continue;
            for (String id : factory.items()) {
                if (!(factory.getMechanic(id) instanceof CustomBlockMechanic block)) continue;
                Key source = block.getModel();
                var targets = type.targets(source);
                var usedModels = new HashSet<Key>();
                usedModels.add(source);
                if (type == CarpentryBlockModels.LANTERN) {
                    Key hangingModel = NexoYamlKt.key(block.getSection(), "hanging_model");
                    usedModels.add(hangingModel == null ? CarpentryBlockModels.append(source, "_hanging") : hangingModel);
                }
                targets.forEach(target -> usedModels.add(target.model()));
                usedModels.forEach(key -> modelUses.merge(key, 1, Integer::sum));
                Key blockstate = block.getBlockData().getMaterial().key();
                blockstateUses.merge(blockstate, 1, Integer::sum);
                blocks.add(new BlockModels(type, block, targets, blockstate, usedModels));
            }
        }

        var pack = event.getResourcePack();
        var overrides = new ArrayList<ModelParentOverrides>();
        for (var models : blocks) {
            applyUvLock(pack, models, blockstateUses);
            try {
                var override = prepare(pack, models, modelUses);
                if (override != null) overrides.add(override);
            } catch (IllegalArgumentException exception) {
                logger.warning("Carpentry model override for " + models.block().getItemID()
                        + " skipped: " + exception.getMessage());
            }
        }
        overrides.forEach(override -> override.apply(pack));
    }

    private void applyUvLock(ResourcePack pack, BlockModels models, Map<Key, Integer> blockstateUses) {
        var mechanics = models.block().getSection().getParent();
        try {
            Boolean uvLock = CarpentryUvLock.configuredValue(mechanics == null ? null : mechanics.getParent());
            if (uvLock == null) return;
            if (blockstateUses.get(models.blockstate()) > 1) {
                throw new IllegalArgumentException("blockstate " + models.blockstate() + " is shared");
            }
            CarpentryUvLock.apply(pack, models.blockstate(), models.usedModels(), uvLock);
        } catch (IllegalArgumentException exception) {
            logger.warning("Carpentry UV lock override for " + models.block().getItemID()
                    + " skipped: " + exception.getMessage());
        }
    }

    private static ModelParentOverrides prepare(ResourcePack pack, BlockModels models, Map<Key, Integer> modelUses) {
        var block = models.block();
        var mechanics = block.getSection().getParent();
        if (mechanics == null || !models.type().supportsOverride()) return null;
        var itemConfig = mechanics.getParent();
        boolean explicit = mechanics.isSet(OVERRIDE);
        boolean bars = models.type() == CarpentryBlockModels.BARS;
        Object parent = explicit ? mechanics.get(OVERRIDE + ".parent_model")
                : bars && itemConfig != null ? itemConfig.get("Pack.parent_model") : null;
        if (!explicit && parent == null) return null;
        if (!(parent instanceof String path) || path.isBlank()) {
            throw new IllegalArgumentException("expected a parent_model resource location");
        }
        Key template = Key.key(path);
        if (!explicit && template.namespace().equals(Key.MINECRAFT_NAMESPACE)) return null;
        for (var target : models.targets()) {
            rejectSharedModel(modelUses, target.model());
        }
        if (!bars) return models.type().prepare(pack, models.targets(), template);

        Key model = block.getModel();
        rejectSharedModel(modelUses, model);
        if (explicit) return BarsModelOverrides.prepare(pack, model, template);

        var item = NexoItems.itemFromId(block.getItemID());
        Key itemModel = item == null ? null : item.getNexoMeta().getModel();
        if (itemModel != null && !model.equals(itemModel) && modelUses.containsKey(itemModel)) {
            throw new IllegalArgumentException("item model " + itemModel + " is shared");
        }
        return BarsModelOverrides.prepareNative(pack, model, template, itemModel);
    }

    private static void rejectSharedModel(Map<Key, Integer> modelUses, Key model) {
        if (modelUses.getOrDefault(model, 0) > 1) {
            throw new IllegalArgumentException("model " + model + " is shared");
        }
    }

    private record BlockModels(CarpentryBlockModels type, CustomBlockMechanic block,
                               List<CarpentryBlockModels.Target> targets, Key blockstate, Set<Key> usedModels) {}
}
