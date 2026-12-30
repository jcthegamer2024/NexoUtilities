package org.sylvarion.nexoutilities.carpentry;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.resourcepack.NexoPostPackGenerateEvent;
import com.nexomc.nexo.mechanics.MechanicsManager;
import com.nexomc.nexo.mechanics.custom_block.CustomBlockMechanic;
import net.kyori.adventure.key.Key;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public final class CarpentryModelOverrides implements Listener {
    private static final String OVERRIDE = "carpentry_model_override";
    private final Logger logger;

    public CarpentryModelOverrides(Logger logger) {
        this.logger = logger;
    }

    // Carpentry 1.6.2 adds its generated models at NORMAL in this event.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPackGenerated(NexoPostPackGenerateEvent event) {
        var factory = MechanicsManager.INSTANCE.mechanicFactory("custom_bars");
        if (factory == null) return;

        var bars = new ArrayList<CustomBlockMechanic>();
        Map<Key, Integer> modelUses = new HashMap<>();
        for (String id : factory.items()) {
            if (factory.getMechanic(id) instanceof CustomBlockMechanic block) {
                bars.add(block);
                modelUses.merge(block.getModel(), 1, Integer::sum);
            }
        }

        var pack = event.getResourcePack();
        var overrides = new ArrayList<BarsModelOverrides>();
        for (var block : bars) {
            var config = block.getSection().getParent();
            if (config == null) continue;
            boolean legacy = config.isSet(OVERRIDE);
            var itemConfig = config.getParent();
            Object parent = legacy ? config.get(OVERRIDE + ".parent_model")
                    : itemConfig == null ? null : itemConfig.get("Pack.parent_model");
            if (!legacy && parent == null) continue;
            try {
                if (!(parent instanceof String path) || path.isBlank()) {
                    throw new IllegalArgumentException("expected a parent_model resource location");
                }
                Key template = Key.key(path);
                if (!legacy && template.namespace().equals(Key.MINECRAFT_NAMESPACE)) continue;
                Key model = block.getModel();
                if (modelUses.get(model) > 1) throw new IllegalArgumentException("BARS model " + model + " is shared");
                if (!legacy) {
                    var item = NexoItems.itemFromId(block.getItemID());
                    if (item != null) BarsModelOverrides.repairItemParent(pack, item.getNexoMeta().getModel(), template);
                    BarsModelOverrides.bindNativeTextures(pack, model);
                }
                overrides.add(BarsModelOverrides.prepare(pack, model, template));
            } catch (IllegalArgumentException exception) {
                logger.warning("Carpentry model override for " + block.getItemID() + " skipped: " + exception.getMessage());
            }
        }
        overrides.forEach(override -> override.apply(pack));
    }
}
