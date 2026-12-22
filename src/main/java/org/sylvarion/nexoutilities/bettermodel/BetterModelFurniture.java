package org.sylvarion.nexoutilities.bettermodel;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.nexomc.nexo.api.NexoFurniture;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurnitureInteractEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurniturePlaceEvent;
import com.nexomc.nexo.mechanics.furniture.FurnitureMechanic;
import com.nexomc.nexo.mechanics.furniture.states.EmptyState;
import com.nexomc.nexo.mechanics.furniture.states.FurnitureState;
import com.nexomc.nexo.mechanics.furniture.states.ModelEngineState;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import io.papermc.paper.event.player.PlayerUntrackEntityEvent;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.event.ModelEventListener;
import kr.toxicity.model.api.event.PluginEndReloadEvent;
import kr.toxicity.model.api.tracker.DummyTracker;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class BetterModelFurniture implements Listener {
    private final Plugin plugin;
    private final Map<Map<String, FurnitureState>, Map<String, FurnitureState>> originals = new IdentityHashMap<>();
    private final Map<UUID, RenderedModel> models = new HashMap<>();
    private Map<UUID, ItemDisplay> pending = new HashMap<>();
    private final Map<UUID, ItemDisplay> loaded = new HashMap<>();
    private final Map<String, Definition> definitions = new HashMap<>();
    private final Map<UUID, ItemDisplay> mixedStates = new HashMap<>();
    private final Map<RenderedModel, Set<Player>> entering = new HashMap<>();
    private final Map<RenderedModel, Set<Player>> retries = new HashMap<>();
    private final Set<UUID> hidden = ConcurrentHashMap.newKeySet();
    private final Set<String> missing = new HashSet<>();
    private final AtomicBoolean blueprintsReloaded = new AtomicBoolean();
    private ModelEventListener blueprintsListener = ModelEventListener.NONE;
    private BukkitTask task;
    private boolean running;
    private int ticks;

    public BetterModelFurniture(Plugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (running) return;
        running = true;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        NexoFurniture.registerItemOverride(plugin,
                furniture -> hidden.contains(furniture.getBaseEntity().getUniqueId()) ? new ItemStack(Material.AIR) : null);
        blueprintsListener = BetterModel.eventBus().subscribe(plugin::isEnabled, PluginEndReloadEvent.class,
                event -> blueprintsReloaded.set(true));
        refreshDefinitions();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void stop() {
        if (!running) return;
        running = false;
        HandlerList.unregisterAll(this);
        blueprintsListener.unregister();
        blueprintsListener = ModelEventListener.NONE;
        blueprintsReloaded.set(false);
        if (task != null) {
            task.cancel();
            task = null;
        }
        ticks = 0;
        pending.clear();
        loaded.clear();
        mixedStates.clear();
        entering.clear();
        retries.clear();
        definitions.clear();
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

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(NexoFurniturePlaceEvent event) {
        if (definitions.containsKey(event.getMechanic().getItemID())) queueSync(event.getBaseEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(NexoFurnitureInteractEvent event) {
        // Nexo can rotate the display directly during interaction without a teleport event.
        if (definitions.containsKey(event.getMechanic().getItemID())) queueSync(event.getBaseEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(EntityTeleportEvent event) {
        var base = loaded.get(event.getEntity().getUniqueId());
        if (base != null) queueSync(base);
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        if (!(event.getEntity() instanceof ItemDisplay base)) return;
        UUID id = base.getUniqueId();
        pending.remove(id);
        loaded.remove(id);
        mixedStates.remove(id);
        closeModel(id);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrack(PlayerTrackEntityEvent event) {
        var model = models.get(event.getEntity().getUniqueId());
        if (model != null) entering.computeIfAbsent(model, ignored -> new HashSet<>()).add(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onUntrack(PlayerUntrackEntityEvent event) {
        var model = models.get(event.getEntity().getUniqueId());
        if (model == null) return;
        Player player = event.getPlayer();
        cancelSpawn(entering, model, player);
        cancelSpawn(retries, model, player);
        if (model.tracker.isSpawned(player.getUniqueId())) model.tracker.remove(BukkitAdapter.adapt(player));
    }

    private static void cancelSpawn(Map<RenderedModel, Set<Player>> queue, RenderedModel model, Player player) {
        var players = queue.get(model);
        if (players != null && players.remove(player) && players.isEmpty()) queue.remove(model);
    }

    void queueSync(ItemDisplay base) {
        if (running) pending.put(base.getUniqueId(), base);
    }

    private void refreshDefinitions() {
        restoreStates();
        missing.clear();
        definitions.clear();
        for (String id : NexoFurniture.furnitureIDs()) {
            FurnitureMechanic mechanic = NexoFurniture.furnitureMechanic(id);
            if (mechanic == null) continue;
            String blueprint = baseModel(mechanic);
            if (!installStates(mechanic, blueprint) && blueprint == null) continue;
            var states = mechanic.getStates();
            boolean mixed = blueprint != null && states != null
                    && states.getStates().values().stream().anyMatch(ModelEngineState.class::isInstance);
            definitions.put(id, new Definition(blueprint, mixed));
        }
        // Discover already loaded furniture when definitions first become eligible.
        pending.putAll(loaded);
        if (definitions.isEmpty()) return;
        for (var world : plugin.getServer().getWorlds()) {
            world.getEntitiesByClass(ItemDisplay.class).forEach(this::queueSync);
        }
    }

    private boolean installStates(FurnitureMechanic mechanic, String baseModel) {
        var nativeStates = mechanic.getStates();
        var config = mechanic.getSection().getConfigurationSection("states");
        if (nativeStates == null || config == null || mechanic.getModelEngineID() != null) return false;

        var states = nativeStates.getStates();
        var replacement = new LinkedHashMap<String, FurnitureState>();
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
        // The BetterModel event can arrive off-thread, after Nexo has loaded its items.
        if (blueprintsReloaded.getAndSet(false)) {
            missing.clear();
            pending.putAll(loaded);
        }
        if (++ticks == 20) {
            ticks = 0;
            // Native ModelEngine states do not notify BetterModel on native-to-native transitions.
            pending.putAll(mixedStates);
        }
        if (!pending.isEmpty()) {
            var toSync = pending;
            pending = new HashMap<>();
            toSync.values().forEach(this::sync);
        }
        if (ticks == 0 && !retries.isEmpty()) {
            retries.forEach((model, players) -> entering.computeIfAbsent(model, ignored -> new HashSet<>())
                    .addAll(players));
            retries.clear();
        }
        if (entering.isEmpty()) return;
        entering.forEach((model, players) -> {
            var tracked = model.base.getTrackedBy();
            for (Player player : players) {
                if (tracked.contains(player) && player.isOnline() && player.getWorld() == model.base.getWorld()
                        && !model.spawn(player)) {
                    retries.computeIfAbsent(model, ignored -> new HashSet<>()).add(player);
                }
            }
        });
        entering.clear();
    }

    private void sync(ItemDisplay base) {
        UUID id = base.getUniqueId();
        var mechanic = base.isValid() ? NexoFurniture.furnitureMechanic(base) : null;
        var definition = mechanic == null ? null : definitions.get(mechanic.getItemID());
        if (definition == null) {
            loaded.remove(id);
            mixedStates.remove(id);
            if (closeModel(id) && base.isValid()) NexoFurniture.refreshFurnitureItem(base);
            return;
        }
        loaded.put(id, base);
        if (definition.mixedStates()) mixedStates.put(id, base);
        else mixedStates.remove(id);
        var state = mechanic.getStates();
        FurnitureState current = state == null ? null : state.currentState(base);
        BetterModelOptions animation = current instanceof BetterModelState betterModel ? betterModel.options : null;
        String blueprint = animation != null ? animation.model()
                : current instanceof ModelEngineState ? null : definition.blueprint();
        var renderer = blueprint == null ? null : BetterModel.modelOrNull(blueprint);
        var existing = models.get(id);
        if (existing != null && existing.tracker.renderer() == renderer && !existing.tracker.isClosed()) {
            existing.move(renderLocation(base.getLocation()));
            existing.apply(current, animation);
            return;
        }
        boolean wasHidden = closeModel(id);
        if (renderer != null) {
            var location = renderLocation(base.getLocation());
            var tracker = renderer.create(BukkitAdapter.adapt(location));
            var model = new RenderedModel(base, tracker, location);
            model.apply(current, animation);
            models.put(id, model);
            hidden.add(id);
            // Existing Paper viewers get no new track event on model creation or replacement.
            for (Player player : base.getTrackedBy()) {
                if (!model.spawn(player)) retries.computeIfAbsent(model, ignored -> new HashSet<>()).add(player);
            }
        } else if (blueprint != null && missing.add(blueprint)) {
            plugin.getLogger().warning("BetterModel furniture blueprint not found: " + blueprint);
        }
        if (wasHidden != hidden.contains(id)) NexoFurniture.refreshFurnitureItem(base);
    }

    private boolean closeModel(UUID id) {
        var model = models.remove(id);
        if (model != null) {
            entering.remove(model);
            retries.remove(model);
            model.tracker.close();
        }
        return hidden.remove(id);
    }

    /** Plays a BetterModel animation on an active furniture model. Call on the server thread. */
    public void playAnimation(ItemDisplay base, String animation) {
        var model = models.get(base.getUniqueId());
        if (model != null) {
            model.play(animation, AnimationModifier.builder().override(true).build());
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

    private record Definition(String blueprint, boolean mixedStates) {}

    private final class RenderedModel {
        private final ItemDisplay base;
        private final DummyTracker tracker;
        private Location location;
        private String stateId;
        private BetterModelOptions stateOptions;
        private String animation;

        private RenderedModel(ItemDisplay base, DummyTracker tracker, Location location) {
            this.base = base;
            this.tracker = tracker;
            this.location = location;
        }

        private void apply(FurnitureState next, BetterModelOptions options) {
            String nextId = next == null ? null : next.getId();
            if (Objects.equals(stateId, nextId) && Objects.equals(stateOptions, options)) return;
            stateId = nextId;
            stateOptions = options;
            if (animation != null) tracker.stopAnimation(animation);
            animation = null;
            if (options == null || options.animation() == null) return;
            var modifier = AnimationModifier.builder().start(options.lerpIn()).end(options.lerpOut())
                    .speed(options.speed()).override(options.force()).build();
            if (play(options.animation(), modifier)) animation = options.animation();
        }

        private boolean play(String name, AnimationModifier modifier) {
            if (name == null || name.isBlank() || tracker.isClosed()) return false;
            if (tracker.animate(name, modifier)) return true;
            if (tracker.renderer().animation(name).isEmpty()) {
                String key = tracker.renderer().name() + "/" + name;
                if (missing.add(key)) plugin.getLogger().warning("BetterModel furniture animation not found: " + key);
            }
            return false;
        }

        private void move(Location next) {
            if (location.equals(next)) return;
            tracker.location(BukkitAdapter.adapt(next));
            location = next;
        }

        private boolean spawn(Player player) {
            UUID id = player.getUniqueId();
            if (tracker.isSpawned(id)) return true;
            tracker.spawn(BukkitAdapter.adapt(player));
            return tracker.isSpawned(id);
        }
    }
}
