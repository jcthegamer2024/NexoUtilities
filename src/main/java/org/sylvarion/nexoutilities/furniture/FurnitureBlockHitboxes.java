package org.sylvarion.nexoutilities.furniture;

import com.nexomc.nexo.api.NexoFurniture;
import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.furniture.NexoFurnitureBreakEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurnitureInteractEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurniturePlaceEvent;
import com.nexomc.nexo.items.ItemBuilder;
import com.nexomc.nexo.mechanics.breakable.Breakable;
import com.nexomc.nexo.mechanics.furniture.BlockLocation;
import com.nexomc.nexo.mechanics.furniture.FurnitureMechanic;
import com.nexomc.protectionlib.ProtectionLib;
import io.papermc.paper.event.player.PlayerPickBlockEvent;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Slab;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.sylvarion.nexoutilities.CustomItemPickBlock;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Level;

public final class FurnitureBlockHitboxes implements Listener {
    private static final Set<String> NATIVE_KEYS = Set.of(
            "barrier", "barriers", "interaction", "interactions", "shulker", "shulkers", "ghast", "ghasts");
    private static final Set<String> BARRIER_KEYS = Set.of("barrier", "barriers");
    private static final String BLOCK_KEY_PREFIX = "furniture_hitbox/";
    private static final NamespacedKey NEXO_PLACED_OFFSET = new NamespacedKey("nexo", "placed_offset");
    private static final Function<String, ItemStack> CREATE_ITEM = resolveItemFactory();

    private final Plugin plugin;
    private final NamespacedKey ownedKey;
    private final Set<Block> pending = new HashSet<>();
    private boolean enabled;

    public FurnitureBlockHitboxes(Plugin plugin) {
        this.plugin = plugin;
        this.ownedKey = new NamespacedKey(plugin, "furniture_hitbox");
    }

    public void configure(boolean enabled, boolean autoInjectPack) {
        this.enabled = enabled;
        var nexo = plugin.getServer().getPluginManager().getPlugin("Nexo");
        if (nexo == null) return;
        try {
            if (SlabResourcePack.sync(plugin.getDataFolder().toPath(), nexo.getDataFolder().toPath(),
                    enabled && autoInjectPack)) {
                plugin.getLogger().info("Slab external pack changed. Run /nexo reload all to regenerate the pack.");
            }
        } catch (java.io.IOException exception) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "Could not update Nexo's slab resource pack", exception);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(NexoFurniturePlaceEvent event) {
        if (!enabled) return;
        var section = event.getMechanic().getSection().getConfigurationSection("hitbox");
        if (section == null || section.getKeys(false).stream().allMatch(NATIVE_KEYS::contains)) return;

        ItemDisplay base = event.getBaseEntity();
        Map<Block, Slab> blocks;
        try {
            blocks = resolveBlocks(section, base, event.getMechanic());
        } catch (IllegalArgumentException exception) {
            event.setCancelled(true);
            plugin.getLogger().warning("Invalid block hitbox for " + event.getMechanic().getItemID()
                    + " (" + exception.getMessage() + ")");
            return;
        }
        for (Block block : blocks.keySet()) {
            ItemDisplay occupying = NexoFurniture.baseEntity(block);
            if (!available(block) || (occupying != null && !occupying.equals(base))
                    || !ProtectionLib.canBuild(event.getPlayer(), block.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }

        var refund = event.getItemInHand().asOne();
        boolean consumed = event.getPlayer().getGameMode() != GameMode.CREATIVE;
        pending.addAll(blocks.keySet());
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            pending.removeAll(blocks.keySet());
            if (event.isCancelled() || !base.isValid()) return;
            if (!blocks.keySet().stream().allMatch(this::available)) {
                if (NexoFurniture.remove(base) && consumed) {
                    event.getPlayer().getInventory().addItem(refund).values().forEach(
                            item -> base.getWorld().dropItemNaturally(base.getLocation(), item));
                }
                return;
            }
            try {
                alignAboveBottomSlab(base, event.getBlock(), event.getMechanic());
            } catch (RuntimeException | LinkageError exception) {
                plugin.getLogger().log(Level.WARNING,
                        "Could not align the furniture display above a slab for " + event.getMechanic().getItemID(),
                        exception);
            }
            var data = base.getLocation().getChunk().getPersistentDataContainer();
            base.getPersistentDataContainer().set(ownedKey, PersistentDataType.BOOLEAN, true);
            blocks.forEach((block, slab) -> {
                data.set(blockKey(block), PersistentDataType.STRING, base.getUniqueId() + " " + slab.getMaterial().name());
                block.setBlockData(slab, false);
            });
        });
    }

    private static void alignAboveBottomSlab(ItemDisplay base, Block placement, FurnitureMechanic mechanic) {
        if (base.getPitch() != 0
                || placement.getY() <= placement.getWorld().getMinHeight()
                || !(placement.getRelative(BlockFace.DOWN).getBlockData() instanceof Slab support)
                || support.getType() != Slab.Type.BOTTOM
                || !FurnitureOffsets.offsetsAgainstBlocks(mechanic)) return;

        var transformation = base.getTransformation();
        var translation = transformation.getTranslation();
        float configuredY = mechanic.getProperties().getTranslation().y();
        if (translation.y() >= configuredY) return;
        var aligned = new Transformation(new Vector3f(translation.x(), configuredY, translation.z()),
                transformation.getLeftRotation(), transformation.getScale(), transformation.getRightRotation());

        // Nexo 1.31 and later also persist the automatic offset separately from the display.
        var data = base.getPersistentDataContainer();
        var offsetType = PersistentDataType.LIST.floats();
        var offset = data.get(NEXO_PLACED_OFFSET, offsetType);
        if (offset == null || offset.size() != 3) {
            base.setTransformation(aligned);
            return;
        }
        data.set(NEXO_PLACED_OFFSET, offsetType, List.of(offset.get(0), 0f, offset.get(2)));
        try {
            base.setTransformation(aligned);
        } catch (RuntimeException | LinkageError exception) {
            try {
                data.set(NEXO_PLACED_OFFSET, offsetType, offset);
            } catch (RuntimeException | LinkageError rollback) {
                exception.addSuppressed(rollback);
            }
            throw exception;
        }
    }

    private Map<Block, Slab> resolveBlocks(ConfigurationSection section, ItemDisplay base, FurnitureMechanic mechanic) {
        var origin = base.getLocation();
        Set<BlockLocation> barriers = new HashSet<>();
        for (var location : mechanic.getHitbox().barrierLocations(origin, origin.getYaw())) {
            barriers.add(new BlockLocation(location));
        }
        Map<Block, Slab> blocks = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            if (BARRIER_KEYS.contains(key)) continue;
            String name = key.toLowerCase(java.util.Locale.ROOT);
            Material material = Material.matchMaterial(name.replaceFirst("_(top|bottom)$", ""));
            if (material == null || !material.isBlock() || !(material.createBlockData() instanceof Slab slab)
                    || !section.isList(key)) {
                throw new IllegalArgumentException("expected a slab material with a list of x,y,z offsets at " + key);
            }
            slab.setType(name.endsWith("_top") ? Slab.Type.TOP : Slab.Type.BOTTOM);
            for (Object value : section.getList(key)) {
                if (!(value instanceof String offset) || !offset.matches("-?\\d+,\\s*-?\\d+,\\s*-?\\d+")) {
                    throw new IllegalArgumentException("expected an x,y,z offset at " + key);
                }
                String[] parts = offset.split(",");
                var relative = new BlockLocation(Integer.parseInt(parts[0]), Integer.parseInt(parts[1].strip()),
                        Integer.parseInt(parts[2].strip()));
                if (Math.abs((long) relative.getX()) > 15 || Math.abs((long) relative.getZ()) > 15
                        || Math.abs((long) relative.getY()) > origin.getWorld().getMaxHeight() - origin.getWorld().getMinHeight()) {
                    throw new IllegalArgumentException("offset exceeds the supported block range");
                }
                var target = relative.groundRotate(origin.getYaw()).add(origin);
                if (target.getBlockX() >> 4 != origin.getBlockX() >> 4
                        || target.getBlockZ() >> 4 != origin.getBlockZ() >> 4
                        || target.getBlockY() < origin.getWorld().getMinHeight()
                        || target.getBlockY() >= origin.getWorld().getMaxHeight()) {
                    throw new IllegalArgumentException("hitboxes must remain in the furniture's chunk and within build height");
                }
                if (barriers.contains(new BlockLocation(target))) {
                    throw new IllegalArgumentException("slab and barrier hitboxes overlap after rotation at offset " + offset);
                }
                if (blocks.putIfAbsent(target.getBlock(), slab) != null) {
                    throw new IllegalArgumentException("multiple hitboxes resolve to the same block");
                }
            }
        }
        if (blocks.isEmpty()) throw new IllegalArgumentException("at least one hitbox offset is required");
        return blocks;
    }

    private boolean available(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                && block.getType().isAir() && !pending.contains(block) && ownerRecord(block) == null;
    }

    public Breakable miningSpeed(Block block) {
        if (!(block.getBlockData() instanceof Slab)) return null;
        ItemDisplay base = slabOwner(block);
        if (base == null) return null;
        var mechanic = NexoFurniture.furnitureMechanic(base);
        return mechanic == null ? null : mechanic.getBreakable();
    }

    public ItemDisplay slabOwner(Block block) {
        String record = ownerRecord(block);
        if (record == null || !record.endsWith(" " + block.getType().name())) return null;
        ItemDisplay base = owner(block, record);
        return base != null && base.getPersistentDataContainer().has(ownedKey) ? base : null;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPickBlock(PlayerPickBlockEvent event) {
        Block block = event.getBlock();
        String record = ownerRecord(block);
        if (record == null || !record.endsWith(" " + block.getType().name())) return;
        ItemDisplay base = owner(block, record);
        if (base == null || !base.getPersistentDataContainer().has(ownedKey)) return;
        var mechanic = NexoFurniture.furnitureMechanic(base);
        if (mechanic == null) return;

        String itemId = mechanic.getItemID();
        CustomItemPickBlock.pick(event, itemId, NexoItems::idFromItem, () -> CREATE_ITEM.apply(itemId));
    }

    private static Function<String, ItemStack> resolveItemFactory() {
        try {
            return NexoItems::createItem;
        } catch (NoSuchMethodError exception) {
            return itemId -> NexoItems.optionalItemFromId(itemId).map(ItemBuilder::build).orElse(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        String record = ownerRecord(block);
        if (record == null) return;
        event.setCancelled(true);
        ItemDisplay base = owner(block, record);
        if (base == null) return;
        var mechanic = NexoFurniture.furnitureMechanic(base);
        if (mechanic == null || !ProtectionLib.canBreak(event.getPlayer(), block.getLocation())
                || !ProtectionLib.canBreak(event.getPlayer(), base.getLocation())) return;

        var breaking = new NexoFurnitureBreakEvent(mechanic, base, event.getPlayer());
        if (breaking.callEvent()) NexoFurniture.remove(base, event.getPlayer(), breaking.getDrop());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null) return;
        String record = ownerRecord(block);
        if (record == null) return;
        ItemDisplay base = owner(block, record);
        if (base != null && event.getHand() == EquipmentSlot.HAND
                && event.useInteractedBlock() != Event.Result.DENY
                && ProtectionLib.canInteract(event.getPlayer(), block.getLocation())
                && ProtectionLib.canInteract(event.getPlayer(), base.getLocation())) {
            var mechanic = NexoFurniture.furnitureMechanic(base);
            if (mechanic != null) {
                var interaction = new NexoFurnitureInteractEvent(mechanic, base, event.getPlayer(), event.getItem(),
                        event.getHand(), event.getInteractionPoint(), Event.Result.DEFAULT,
                        Event.Result.DENY, event.getBlockFace());
                interaction.setCanRotate(Event.Result.DENY);
                interaction.callEvent();
            }
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        if (event.getCause() == EntityRemoveEvent.Cause.UNLOAD || !(event.getEntity() instanceof ItemDisplay base)
                || !base.getPersistentDataContainer().has(ownedKey)) return;
        var location = base.getLocation();
        if (base.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
            removeBlocks(location.getChunk(), base.getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(ownedKey)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onReplace(BlockPlaceEvent event) {
        if (ownerRecord(event.getBlockPlaced()) != null || pending.contains(event.getBlockPlaced())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (ownerRecord(event.getToBlock()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (ownerRecord(event.getBlock()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (ownerRecord(event.getBlock()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> ownerRecord(block) != null)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> ownerRecord(block) != null)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> ownerRecord(block) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> ownerRecord(block) != null);
    }

    private NamespacedKey blockKey(Block block) {
        return new NamespacedKey(plugin, BLOCK_KEY_PREFIX + (block.getX() & 15) + "/" + block.getY()
                + "/" + (block.getZ() & 15));
    }

    private String ownerRecord(Block block) {
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) return null;
        return block.getChunk().getPersistentDataContainer().get(blockKey(block), PersistentDataType.STRING);
    }

    private ItemDisplay owner(Block block, String record) {
        UUID id = UUID.fromString(record.substring(0, record.indexOf(' ')));
        return block.getWorld().getEntity(id) instanceof ItemDisplay display ? display : null;
    }

    private void removeBlocks(Chunk chunk, UUID id) {
        var data = chunk.getPersistentDataContainer();
        for (NamespacedKey key : data.getKeys()) {
            if (!key.getNamespace().equals(ownedKey.getNamespace()) || !key.getKey().startsWith(BLOCK_KEY_PREFIX)) continue;
            String record = data.get(key, PersistentDataType.STRING);
            if (record == null || !record.startsWith(id + " ")) continue;
            String[] position = key.getKey().substring(BLOCK_KEY_PREFIX.length()).split("/");
            var block = chunk.getBlock(Integer.parseInt(position[0]), Integer.parseInt(position[1]), Integer.parseInt(position[2]));
            if (block.getType().name().equals(record.substring(record.indexOf(' ') + 1))) block.setType(Material.AIR, false);
            data.remove(key);
        }
    }
}
