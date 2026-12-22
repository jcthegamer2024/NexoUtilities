package org.sylvarion.nexoutilities.bettermodel;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.nexomc.nexo.api.NexoFurniture;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.mechanics.furniture.FurnitureMechanic;
import com.nexomc.nexo.mechanics.furniture.states.EmptyState;
import com.nexomc.nexo.mechanics.furniture.states.FurnitureState;
import com.nexomc.nexo.mechanics.furniture.states.ModelEngineState;
import io.papermc.paper.event.player.PlayerUntrackEntityEvent;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.tracker.DummyTracker;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BetterModelFurniture implements Listener {
    private final Plugin plugin;
    private final Map<Map<String, FurnitureState>, Map<String, FurnitureState>> originals = new IdentityHashMap<>();
    private final Map<UUID, RenderedModel> models = new HashMap<>();
    private final Map<UUID, ItemDisplay> pending = new HashMap<>();
    private final Map<UUID, ItemDisplay> loaded = new HashMap<>();
    private final Set<String> furnitureIds = new HashSet<>();
    private final Set<UUID> hidden = ConcurrentHashMap.newKeySet();
    private final Set<String> missing = new HashSet<>();
    private BukkitTask task;
    private boolean running;
    private int ticks;

    public BetterModelFurniture(Plugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        running = true;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        NexoFurniture.registerItemOverride(plugin,
                furniture -> hidden.contains(furniture.getBaseEntity().getUniqueId()) ? new ItemStack(Material.AIR) : null);
        refreshDefinitions();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void stop() {
        running = false;
        HandlerList.unregisterAll(this);
        if (task != null) task.cancel();
        pending.clear();
        loaded.clear();
        furnitureIds.clear();
        restoreStates();
        NexoFurniture.unregisterItemOverrides(plugin);
        for (RenderedModel model : models.values()) {
            model.tracker.close();
            if (model.base.isValid()) NexoFurniture.refreshFurnitureItem(model.base);
        }
        hidden.clear();
        models.clear();
        missing.clear();
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onItemsLoaded(NexoItemsLoadedEvent event) {
        refreshDefinitions();
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof ItemDisplay base) queueSync(base);
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        if (!(event.getEntity() instanceof ItemDisplay base)) return;
        UUID id = base.getUniqueId();
        pending.remove(id);
        loaded.remove(id);
        closeModel(id);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onUntrack(PlayerUntrackEntityEvent event) {
        var model = models.get(event.getEntity().getUniqueId());
        if (model != null) model.removeViewer(event.getPlayer());
    }

    void queueSync(ItemDisplay base) {
        if (running) pending.put(base.getUniqueId(), base);
    }

    private void refreshDefinitions() {
        restoreStates();
        missing.clear();
        furnitureIds.clear();
        for (String id : NexoFurniture.furnitureIDs()) {
            FurnitureMechanic mechanic = NexoFurniture.furnitureMechanic(id);
            if (mechanic != null && (installStates(mechanic) || baseModel(mechanic) != null)) furnitureIds.add(id);
        }
        for (var world : plugin.getServer().getWorlds()) {
            world.getEntitiesByClass(ItemDisplay.class).forEach(this::queueSync);
        }
    }

    private boolean installStates(FurnitureMechanic mechanic) {
        var nativeStates = mechanic.getStates();
        var config = mechanic.getSection().getConfigurationSection("states");
        if (nativeStates == null || config == null || mechanic.getModelEngineID() != null) return false;

        var states = nativeStates.getStates();
        var replacement = new LinkedHashMap<String, FurnitureState>();
        String baseModel = baseModel(mechanic);
        for (String id : config.getKeys(false)) {
            var section = config.getConfigurationSection(id);
            if (section == null || !states.containsKey(id)) continue;
            String type = section.getString("bettermodel_type");
            if (type == null) continue;
            try {
                replacement.put(id, new BetterModelState(this, config, section,
                        BetterModelOptions.read(type, section, baseModel)));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Skipping BetterModel furniture state " + mechanic.getItemID() + "."
                        + id + ": " + exception.getMessage());
            }
        }
        if (replacement.isEmpty()) return false;

        originals.put(states, new LinkedHashMap<>(states));
        states.putAll(replacement);
        // A leading DEFAULT placeholder is an EmptyState to Nexo's parser, which skips the implicit empty entry.
        states.putIfAbsent("", new EmptyState(config));
        return true;
    }

    private void restoreStates() {
        originals.forEach((states, previous) -> {
            states.clear();
            states.putAll(previous);
        });
        originals.clear();
    }

    private void tick() {
        var toSync = new HashMap<>(pending);
        pending.clear();
        // BetterModel can reload its blueprints after Nexo fires the items-loaded event.
        boolean recheck = ++ticks == 20;
        if (recheck) {
            toSync.putAll(loaded);
            ticks = 0;
        }
        toSync.values().forEach(this::sync);
        for (RenderedModel model : models.values()) model.syncViewers(recheck);
    }

    private void sync(ItemDisplay base) {
        UUID id = base.getUniqueId();
        var mechanic = base.isValid() ? NexoFurniture.furnitureMechanic(base) : null;
        if (mechanic == null || !furnitureIds.contains(mechanic.getItemID())) {
            loaded.remove(id);
            if (closeModel(id) && base.isValid()) NexoFurniture.refreshFurnitureItem(base);
            return;
        }
        loaded.put(id, base);
        var state = mechanic.getStates();
        FurnitureState current = state == null ? null : state.currentState(base);
        BetterModelOptions animation = current instanceof BetterModelState betterModel ? betterModel.options : null;
        String blueprint = animation != null ? animation.model()
                : current instanceof ModelEngineState ? null : baseModel(mechanic);
        var renderer = blueprint == null ? null : BetterModel.modelOrNull(blueprint);
        var existing = models.get(id);
        if (existing != null && existing.tracker.renderer() == renderer && !existing.tracker.isClosed()) {
            existing.apply(current, animation);
            return;
        }
        boolean wasHidden = closeModel(id);
        if (renderer != null) {
            var tracker = renderer.create(BukkitAdapter.adapt(renderLocation(base.getLocation())));
            var model = new RenderedModel(base, tracker);
            model.apply(current, animation);
            models.put(id, model);
            hidden.add(id);
        } else if (blueprint != null && missing.add(blueprint)) {
            plugin.getLogger().warning("BetterModel furniture blueprint not found: " + blueprint);
        }
        if (wasHidden != hidden.contains(id)) NexoFurniture.refreshFurnitureItem(base);
    }

    private boolean closeModel(UUID id) {
        var model = models.remove(id);
        if (model != null) model.tracker.close();
        return hidden.remove(id);
    }

    public void playAnimation(ItemDisplay base, String animation) {
        var model = models.get(base.getUniqueId());
        if (model == null || model.tracker.isClosed()) return;
        var modifier = AnimationModifier.builder().override(true).build();
        if (!model.tracker.animate(animation, modifier) && model.tracker.renderer().animation(animation).isEmpty()
                && missing.add(model.tracker.renderer().name() + "/" + animation)) {
            plugin.getLogger().warning("BetterModel furniture animation not found: "
                    + model.tracker.renderer().name() + "/" + animation);
        }
    }

    private static String baseModel(FurnitureMechanic mechanic) {
        if (mechanic.getModelEngineID() != null) return null;
        String model = mechanic.getSection().getString("bettermodel_id");
        return model == null || model.isBlank() ? null : model;
    }

    private static Location renderLocation(Location baseLocation) {
        // Match Nexo's ModelEngine height correction on the packet model.
        baseLocation.setY(Math.floor(baseLocation.getY()));
        return baseLocation;
    }

    private final class RenderedModel {
        private final ItemDisplay base;
        private final DummyTracker tracker;
        private final Set<Player> viewers = new HashSet<>();
        private FurnitureState state;
        private String animation;

        private RenderedModel(ItemDisplay base, DummyTracker tracker) {
            this.base = base;
            this.tracker = tracker;
        }

        private void apply(FurnitureState next, BetterModelOptions options) {
            if (state == next) return;
            state = next;
            if (animation != null) tracker.stopAnimation(animation);
            animation = options == null ? null : options.animation();
            if (animation == null) return;
            var modifier = AnimationModifier.builder().start(options.lerpIn()).end(options.lerpOut())
                    .speed(options.speed()).override(options.force()).build();
            if (!tracker.animate(animation, modifier) && tracker.renderer().animation(animation).isEmpty()
                    && missing.add(options.model() + "/" + animation)) {
                plugin.getLogger().warning("BetterModel furniture animation not found: " + options.model() + "/" + animation);
            }
        }

        private void removeViewer(Player player) {
            if (viewers.remove(player)) tracker.remove(BukkitAdapter.adapt(player));
        }

        private void syncViewers(boolean retryMissing) {
            tracker.location(BukkitAdapter.adapt(renderLocation(base.getLocation())));
            var tracked = base.getTrackedBy();
            viewers.removeIf(player -> {
                if (tracked.contains(player)) return false;
                tracker.remove(BukkitAdapter.adapt(player));
                return true;
            });
            for (Player player : tracked) {
                boolean enteredRange = viewers.add(player);
                if ((enteredRange || retryMissing) && !tracker.isSpawned(player.getUniqueId())) {
                    tracker.spawn(BukkitAdapter.adapt(player));
                }
            }
        }
    }
}
