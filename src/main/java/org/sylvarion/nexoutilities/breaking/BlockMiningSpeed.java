package org.sylvarion.nexoutilities.breaking;

import com.nexomc.nexo.api.NexoBlocks;
import com.nexomc.nexo.mechanics.breakable.Breakable;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class BlockMiningSpeed implements Listener {
    private final Map<Player, Mining> active = new HashMap<>();
    private final Map<Player, Integer> suppressed = new HashMap<>();
    private final AttributeModifier suppressPrediction;
    private final Function<Block, Breakable> furnitureBreakable;
    private boolean stringBlocksEnabled;
    private BukkitTask task;

    public BlockMiningSpeed(Plugin plugin, Function<Block, Breakable> furnitureBreakable) {
        this.furnitureBreakable = furnitureBreakable;
        // Suppress client-side removal while a server-side timer controls the break.
        suppressPrediction = new AttributeModifier(new NamespacedKey(plugin, "string_block_prediction"),
                -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }

    public void setStringBlocksEnabled(boolean enabled) {
        stringBlocksEnabled = enabled;
    }

    public void start(Plugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.LEFT_CLICK_BLOCK && breakable(event.getClickedBlock()) == null) {
            clear(event.getPlayer());
            setPredictionSuppressed(event.getPlayer(), false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(BlockDamageEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        var breakable = breakable(block);
        clear(player);
        if (event.isCancelled() || !canMine(player) || breakable == null) return;

        // Stop the server's vanilla break and skip Nexo's HIGHEST mining modifier.
        event.setCancelled(true);
        int now = Bukkit.getCurrentTick();
        Integer suppressedSince = suppressed.get(player);
        boolean tripwire = block.getType() == Material.TRIPWIRE;
        if (event.getInstaBreak() || (tripwire && (suppressedSince == null
                || now - suppressedSince <= player.getPing() / 50))) {
            // An instant prediction produces no abort packet if attack is released.
            // Wait for a fresh attempt after the client has received the modifier.
            setPredictionSuppressed(player, true);
            player.sendBlockChange(block.getLocation(), block.getBlockData());
            return;
        }

        // Read Nexo's mining time with the player's normal attributes.
        setPredictionSuppressed(player, false);
        int ticks;
        try {
            ticks = Math.max(1, breakable.breakTime(player));
        } finally {
            setPredictionSuppressed(player, true);
            if (suppressedSince != null) suppressed.put(player, suppressedSince);
        }
        active.put(player, new Mining(block, breakable, event.getItemInHand().clone(), ticks, now));
    }

    @EventHandler
    public void onAbort(BlockDamageAbortEvent event) {
        Mining mining = active.get(event.getPlayer());
        if (mining != null && mining.block.equals(event.getBlock())) {
            clear(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        active.remove(player);
        setPredictionSuppressed(player, false);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        HandlerList.unregisterAll(this);
        active.forEach(BlockMiningSpeed::clearCracks);
        active.clear();
        for (Player player : Set.copyOf(suppressed.keySet())) setPredictionSuppressed(player, false);
    }

    private void tick() {
        int now = Bukkit.getCurrentTick();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Block target = canMine(player) ? targetBlock(player) : null;
            var breakable = breakable(target);
            setPredictionSuppressed(player, breakable != null);

            Mining mining = active.get(player);
            if (mining == null) continue;
            if (!mining.block.equals(target) || mining.breakable != breakable
                    || !mining.tool.equals(player.getInventory().getItemInMainHand())) {
                clear(player);
                continue;
            }

            int elapsed = now - mining.started;
            if (elapsed >= mining.ticks) {
                clear(player);
                // Use Paper's regular break event so Nexo and protection plugins handle it.
                player.breakBlock(mining.block);
            } else {
                float progress = (float) elapsed / mining.ticks;
                int stage = (int) (9 * progress);
                if (stage != mining.stage) {
                    mining.stage = stage;
                    player.sendBlockDamage(mining.block.getLocation(), progress, -player.getEntityId());
                }
            }
        }
    }

    private static boolean canMine(Player player) {
        return !player.isDead() && (player.getGameMode() == GameMode.SURVIVAL
                || player.getGameMode() == GameMode.ADVENTURE);
    }

    private static Block targetBlock(Player player) {
        var range = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
        if (range == null || range.getValue() <= 0) return null;
        var eye = player.getEyeLocation();
        var direction = eye.getDirection();
        var end = eye.clone().add(direction.clone().multiply(range.getValue()));
        var world = player.getWorld();
        // The ray may cross a chunk boundary. Check its bounds before tracing.
        for (int x = Math.min(eye.getBlockX(), end.getBlockX()) >> 4;
             x <= Math.max(eye.getBlockX(), end.getBlockX()) >> 4; x++) {
            for (int z = Math.min(eye.getBlockZ(), end.getBlockZ()) >> 4;
                 z <= Math.max(eye.getBlockZ(), end.getBlockZ()) >> 4; z++) {
                if (!world.isChunkLoaded(x, z)) return null;
            }
        }
        var hit = world.rayTraceBlocks(eye, direction, range.getValue(), FluidCollisionMode.NEVER, false);
        return hit == null ? null : hit.getHitBlock();
    }

    private Breakable breakable(Block block) {
        if (block == null) return null;
        if (block.getType() != Material.TRIPWIRE) return furnitureBreakable.apply(block);
        if (!stringBlocksEnabled) return null;
        var mechanic = NexoBlocks.stringMechanic(block);
        if (mechanic == null || (!mechanic.getSection().isSet("hardness")
                && mechanic.getBreakable().getDrop().getBestTool() == null)) return null;
        double hardness = mechanic.getBreakable().getHardness();
        return Double.isFinite(hardness) && hardness > 0 ? mechanic.getBreakable() : null;
    }

    private void setPredictionSuppressed(Player player, boolean suppress) {
        if (suppress) {
            if (suppressed.containsKey(player)) return;
            var attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
            if (attribute != null) {
                attribute.addTransientModifier(suppressPrediction);
                suppressed.put(player, Bukkit.getCurrentTick());
            }
        } else if (suppressed.remove(player) != null) {
            var attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
            if (attribute != null) attribute.removeModifier(suppressPrediction);
        }
    }

    private void clear(Player player) {
        Mining mining = active.remove(player);
        if (mining != null) clearCracks(player, mining);
    }

    private static void clearCracks(Player player, Mining mining) {
        if (player.getWorld().equals(mining.block.getWorld())) {
            player.sendBlockDamage(mining.block.getLocation(), 0, -player.getEntityId());
        }
    }

    private static final class Mining {
        private final Block block;
        private final Breakable breakable;
        private final ItemStack tool;
        private final int ticks;
        private final int started;
        private int stage = -1;

        private Mining(Block block, Breakable breakable, ItemStack tool, int ticks, int started) {
            this.block = block;
            this.breakable = breakable;
            this.tool = tool;
            this.ticks = ticks;
            this.started = started;
        }
    }
}
