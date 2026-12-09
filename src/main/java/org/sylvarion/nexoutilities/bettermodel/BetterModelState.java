package org.sylvarion.nexoutilities.bettermodel;

import com.nexomc.nexo.mechanics.furniture.states.FurnitureState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ItemDisplay;

final class BetterModelState extends FurnitureState {
    private final BetterModelFurniture module;
    final BetterModelOptions options;

    BetterModelState(BetterModelFurniture module, ConfigurationSection states,
                     ConfigurationSection section, BetterModelOptions options) {
        super(nativeSettings(states, section));
        this.module = module;
        this.options = options;
    }

    private static ConfigurationSection nativeSettings(ConfigurationSection states, ConfigurationSection section) {
        var settings = new YamlConfiguration().createSection(section.getName());
        settings.set("conditions", section.get("conditions"));
        for (String key : new String[]{"reset_after", "next_after"}) {
            settings.set(key, section.isSet(key) ? section.get(key) : states.get(key));
        }
        return settings;
    }

    @Override
    protected void doSetState(ItemDisplay base) {
        super.doSetState(base);
        module.queueSync(base);
    }

    @Override
    protected void doUnsetState(ItemDisplay base) {
        module.queueSync(base);
    }
}
