package org.sylvarion.nexoutilities.launchpad;

import com.nexomc.nexo.api.NexoFurniture;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurnitureInteractEvent;
import com.nexomc.nexo.mechanics.furniture.FurnitureMechanic;
import com.nexomc.protectionlib.ProtectionLib;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.NumberConversions;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class LaunchPads implements Listener {
    private static final double SURFACE_TOLERANCE = 0.001;
    private static final int FALL_PROTECTION_TICKS = 200;
    private final Plugin plugin;
    private final Function<Block, ItemDisplay> slabOwner;
    private final BiConsumer<ItemDisplay, String> animate;
    private final Map<String, LaunchPadOptions> definitions = new HashMap<>();
    private final Map<Player, Cooldown> cooldowns = new HashMap<>();
    private final Map<Player, Integer> protectedPlayers = new HashMap<>();
    private BukkitTask protectionTask;
    private boolean hasStepPads;

    public LaunchPads(Plugin plugin, Function<Block, ItemDisplay> slabOwner, BiConsumer<ItemDisplay, String> animate) {
        this.plugin = plugin;
        this.slabOwner = slabOwner;
        this.animate = animate;
    }

    public void start() {
        reloadDefinitions();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void stop() {
        HandlerList.unregisterAll(this);
        definitions.clear();
        hasStepPads = false;
        cooldowns.clear();
        protectedPlayers.clear();
        stopProtectionTask();
    }

    @EventHandler
    public void onItemsLoaded(NexoItemsLoadedEvent event) {
        reloadDefinitions();
    }

    private void reloadDefinitions() {
        definitions.clear();
        hasStepPads = false;
        for (String id : NexoFurniture.furnitureIDs()) {
            var mechanic = NexoFurniture.furnitureMechanic(id);
            if (mechanic == null || !mechanic.getSection().contains("launch_pad")) continue;
            try {
                var section = mechanic.getSection().getConfigurationSection("launch_pad");
                if (section == null) throw new IllegalArgumentException("launch_pad must be a section");
                var options = LaunchPadOptions.read(section);
                definitions.put(id, options);
                hasStepPads |= options.activation() != LaunchPadOptions.Activation.RIGHT_CLICK;
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid launch pad on Nexo furniture " + id + ": " + exception.getMessage());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(NexoFurnitureInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getUseFurniture() == Event.Result.DENY) return;
        var options = options(event.getMechanic());
        if (options != null && options.activation() == LaunchPadOptions.Activation.RIGHT_CLICK) {
            var player = event.getPlayer();
            launch(player, event.getBaseEntity(), options, event.getInteractionPoint(), player.getLocation().getYaw());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!hasStepPads || !event.hasChangedPosition()) return;
        var from = event.getFrom();
        var to = event.getTo();
        var player = event.getPlayer();
        if (to.getWorld() != from.getWorld() || to.getY() > from.getY() + SURFACE_TOLERANCE
                || player.isFlying() || player.isInsideVehicle() || player.isGliding()
                || player.isSwimming() || player.getGameMode() == GameMode.SPECTATOR) return;
        // A block or slab top is always at a whole or half block height.
        if (Math.abs(to.getY() * 2 - Math.rint(to.getY() * 2)) > SURFACE_TOLERANCE * 2) return;

        double halfWidth = player.getWidth() / 2;
        boolean sneaking = player.isSneaking();
        var surface = surface(to, halfWidth, sneaking, null);
        if (surface != null && surface(from, halfWidth, sneaking, surface.base()) == null) {
            launch(player, surface.base(), surface.options(), surface.block().getLocation(), to.getYaw());
        }
    }

    private Surface surface(Location feet, double halfWidth, boolean sneaking, ItemDisplay required) {
        int y = NumberConversions.floor(feet.getY() - SURFACE_TOLERANCE);
        World world = feet.getWorld();
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) return null;
        int maxX = NumberConversions.floor(feet.getX() + halfWidth - SURFACE_TOLERANCE);
        int maxZ = NumberConversions.floor(feet.getZ() + halfWidth - SURFACE_TOLERANCE);
        for (int x = NumberConversions.floor(feet.getX() - halfWidth + SURFACE_TOLERANCE); x <= maxX; x++) {
            for (int z = NumberConversions.floor(feet.getZ() - halfWidth + SURFACE_TOLERANCE); z <= maxZ; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                var block = world.getBlockAt(x, y, z);
                if (block.getType().name().endsWith("_SLAB") && block.getBlockData() instanceof Slab slab
                        && atSurface(feet.getY(), y + (slab.getType() == Slab.Type.BOTTOM ? 0.5 : 1))) {
                    var surface = stepSurface(slabOwner.apply(block), block, required, sneaking, false);
                    if (surface != null) return surface;
                }
                // Nexo can send barriers to the client while the server block remains air.
                if (atSurface(feet.getY(), y + 1)) {
                    var surface = stepSurface(NexoFurniture.baseEntity(block), block, required, sneaking, true);
                    if (surface != null) return surface;
                }
            }
        }
        return null;
    }

    private Surface stepSurface(ItemDisplay base, Block block, ItemDisplay required, boolean sneaking, boolean barrier) {
        if (base == null || !base.isValid() || (required != null && !required.equals(base))) return null;
        var mechanic = NexoFurniture.furnitureMechanic(base);
        var options = options(mechanic);
        if (options == null || !options.activation().acceptsStep(sneaking)) return null;
        if (barrier) {
            // The position lookup also returns interaction hitboxes, which have no top surface.
            var origin = base.getLocation();
            boolean matches = false;
            for (var position : mechanic.getHitbox().barrierLocations(origin, origin.getYaw())) {
                if (position.getBlockX() == block.getX() && position.getBlockY() == block.getY()
                        && position.getBlockZ() == block.getZ()) {
                    matches = true;
                    break;
                }
            }
            if (!matches) return null;
        }
        return new Surface(base, block, options);
    }

    private static boolean atSurface(double feetY, double topY) {
        return Math.abs(feetY - topY) <= SURFACE_TOLERANCE;
    }

    private LaunchPadOptions options(FurnitureMechanic mechanic) {
        return mechanic == null ? null : definitions.get(mechanic.getItemID());
    }

    private void launch(Player player, ItemDisplay base, LaunchPadOptions options, Location activationPoint,
                        float playerYaw) {
        int now = plugin.getServer().getCurrentTick();
        var cooldown = cooldowns.get(player);
        if ((cooldown != null && cooldown.blocks(now)) || !base.isValid() || player.isInsideVehicle()
                || (!options.permission().isEmpty() && !player.hasPermission(options.permission()))) return;
        Location origin = base.getLocation();
        if (!ProtectionLib.canInteract(player, origin)
                || (activationPoint != null && !ProtectionLib.canInteract(player, activationPoint))) return;

        float yaw = options.direction().yaw(origin.getYaw(), playerYaw);
        var velocity = options.velocity().atYaw(yaw);
        if (options.preserveVelocity()) {
            velocity.add(player.getVelocity());
            double speed = velocity.length();
            if (speed > LaunchVelocity.MAX_SPEED) velocity.multiply(LaunchVelocity.MAX_SPEED / speed);
        }
        player.setVelocity(velocity);
        cooldowns.put(player, new Cooldown(now, options.cooldown()));
        protectedPlayers.remove(player);
        if (options.preventFallDamage()) {
            protectedPlayers.put(player, now);
            if (protectionTask == null) {
                protectionTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::checkLandings, 1, 1);
            }
        }
        if (!options.sound().isEmpty()) {
            base.getWorld().playSound(origin, options.sound(), options.volume(), options.pitch());
        }
        if (!options.animation().isEmpty()) animate.accept(base, options.animation());
    }

    // Ground contact only ends protection, so the player's reported ground state is sufficient here.
    @SuppressWarnings("deprecation")
    private void checkLandings() {
        int now = plugin.getServer().getCurrentTick();
        protectedPlayers.entrySet().removeIf(entry -> {
            Player player = entry.getKey();
            int elapsed = now - entry.getValue();
            return elapsed >= FALL_PROTECTION_TICKS || (elapsed >= 2 && player.isOnGround())
                    || player.isInWater() || player.isFlying() || player.isGliding() || player.isInsideVehicle();
        });
        if (protectedPlayers.isEmpty()) stopProtectionTask();
    }

    private void stopProtectionTask() {
        if (protectionTask == null) return;
        protectionTask.cancel();
        protectionTask = null;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)) return;
        Integer launched = protectedPlayers.remove(player);
        if (launched != null && plugin.getServer().getCurrentTick() - launched < FALL_PROTECTION_TICKS) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        protectedPlayers.remove(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        protectedPlayers.remove(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        protectedPlayers.remove(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        protectedPlayers.remove(event.getPlayer());
        cooldowns.remove(event.getPlayer());
    }

    private record Surface(ItemDisplay base, Block block, LaunchPadOptions options) {}

    private record Cooldown(int tick, int duration) {
        boolean blocks(int now) {
            return now - tick < Math.max(1, duration);
        }
    }
}
