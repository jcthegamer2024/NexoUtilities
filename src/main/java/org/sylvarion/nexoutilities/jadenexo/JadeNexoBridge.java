package org.sylvarion.nexoutilities.jadenexo;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.regex.Pattern;

import com.nexomc.nexo.api.NexoBlocks;
import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.items.ItemBuilder;
import com.nexomc.nexo.mechanics.custom_block.noteblock.NoteBlockMechanic;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitTask;

public final class JadeNexoBridge implements Listener, PluginMessageListener {
    static final String QUERY = "jadenexo:block_query_v1";
    static final String REPLY = "jadenexo:block_reply_v1";
    private static final Set<String> SUPPORTED = Set.of(
            "minecraft:note_block", "minecraft:tripwire", "minecraft:chorus_plant");
    private static final Pattern CARPENTRY = Pattern.compile("minecraft:waxed_(?:exposed_|weathered_|oxidized_)?"
            + "(?:cut_copper_(?:stairs|slab)|copper_(?:door|trapdoor|grate|lantern|bars|chain)|lightning_rod)");
    private static final int MAX_CACHE_SIZE = 2048;
    private static final int MAX_LOOKUPS_PER_TICK = 4;
    private static final int MAX_PENDING = 32;
    private static final long CACHE_LIFETIME = TimeUnit.SECONDS.toNanos(30);
    private final Plugin plugin;
    private final Function<String, BlockName> lookup;
    private final Map<UUID, Long> lastQueries = new HashMap<>();
    private final LinkedHashMap<String, CachedReply> replies = new LinkedHashMap<>(128, 0.75f, true);
    private final Map<String, PendingReply> pending = new HashMap<>();
    private BukkitTask deliveryTask;
    private int lookupTick;
    private int lookupsThisTick;

    public JadeNexoBridge(Plugin plugin) {
        this(plugin, JadeNexoBridge::findBlockName);
    }

    JadeNexoBridge(Plugin plugin, Function<String, BlockName> lookup) {
        this.plugin = plugin;
        this.lookup = lookup;
    }

    public void start() {
        var server = plugin.getServer();
        var messenger = server.getMessenger();
        messenger.registerOutgoingPluginChannel(plugin, REPLY);
        messenger.registerIncomingPluginChannel(plugin, QUERY, this);
        server.getPluginManager().registerEvents(this, plugin);
        deliveryTask = server.getScheduler().runTaskTimer(plugin, this::deliverReplies, 1L, 1L);
    }

    public void stop() {
        var messenger = plugin.getServer().getMessenger();
        messenger.unregisterIncomingPluginChannel(plugin, QUERY, this);
        messenger.unregisterOutgoingPluginChannel(plugin, REPLY);
        HandlerList.unregisterAll(this);
        if (deliveryTask != null) deliveryTask.cancel();
        deliveryTask = null;
        pending.values().forEach(work -> work.encoding().cancel(false));
        pending.clear();
        replies.clear();
        lastQueries.clear();
        lookupTick = 0;
        lookupsThisTick = 0;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastQueries.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] bytes) {
        if (!QUERY.equals(channel) || bytes.length == 0 || bytes.length > 256
                || !player.getListeningPluginChannels().contains(REPLY)) {
            return;
        }
        long now = System.nanoTime();
        UUID playerId = player.getUniqueId();
        Long previous = lastQueries.get(playerId);
        if (previous != null && now - previous < TimeUnit.MILLISECONDS.toNanos(75)) {
            return;
        }
        lastQueries.put(playerId, now);

        String state = new String(bytes, StandardCharsets.UTF_8);
        int properties = state.indexOf('[');
        if (properties < 0 || state.indexOf('\0') >= 0) {
            return;
        }
        String block = state.substring(0, properties);
        // Carpentry registers its waxed states with Nexo's custom block registry.
        if (!SUPPORTED.contains(block) && !(CARPENTRY.matcher(block).matches()
                && plugin.getServer().getPluginManager().isPluginEnabled("Carpentry"))) return;

        CachedReply cached = replies.get(state);
        if (cached != null && now - cached.createdAt() < CACHE_LIFETIME) {
            player.sendPluginMessage(plugin, REPLY, cached.bytes());
            return;
        }
        int tick = plugin.getServer().getCurrentTick();
        if (lookupTick != tick) {
            lookupTick = tick;
            lookupsThisTick = 0;
        }
        if (lookupsThisTick >= MAX_LOOKUPS_PER_TICK || pending.size() >= MAX_PENDING || pending.containsKey(state)) {
            return;
        }
        lookupsThisTick++;
        BlockName blockName = lookup.apply(state);
        if (blockName == null) return;

        var encoding = new FutureTask<>(() -> encodeReply(state, blockName));
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, encoding);
        pending.put(state, new PendingReply(playerId, encoding));
    }

    private void deliverReplies() {
        var iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            String state = entry.getKey();
            PendingReply work = entry.getValue();
            if (!work.encoding().isDone()) continue;
            iterator.remove();
            try {
                cacheAndSend(state, work.playerId(), work.encoding().get());
            } catch (ExecutionException exception) {
                plugin.getLogger().log(Level.WARNING, "Could not encode JadeNexo reply", exception.getCause());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    // Bukkit block data and Nexo's registry and item builders stay on the server thread.
    private static BlockName findBlockName(String state) {
        BlockData data;
        try {
            data = Bukkit.createBlockData(state);
        } catch (IllegalArgumentException invalidState) {
            return null;
        }
        var mechanic = NexoBlocks.customBlockMechanic(data);
        if (mechanic == null) {
            return new BlockName(null, "", "");
        }
        String itemId = mechanic.getItemID();
        // A directional state can resolve to a generated child with no item of its own.
        if (mechanic instanceof NoteBlockMechanic noteBlock && noteBlock.getDirectional() != null) {
            String parentId = noteBlock.getDirectional().getParentBlock();
            if (parentId != null) {
                var parentItem = NexoItems.itemFromId(parentId);
                if (parentItem != null) {
                    return describeItem(parentId, parentItem);
                }
            }
        }
        var builder = NexoItems.itemFromId(itemId);
        if (builder == null) {
            return new BlockName(null, "", "");
        }
        return describeItem(itemId, builder);
    }

    private static BlockName describeItem(String itemId, ItemBuilder builder) {
        Component name = builder.getCustomName();
        if (name == null) {
            name = builder.getItemName();
        }
        var itemModel = builder.getItemModel();
        String model = itemModel == null ? "" : itemModel.asString();
        return new BlockName(name, itemId, model);
    }

    static byte[] encodeReply(String state, BlockName block) {
        String name = block.component() == null ? "" :
                PlainTextComponentSerializer.plainText().serialize(block.component()).replace("\u0000", "");
        byte[] bytes = (state + '\0' + (name.isBlank() ? block.itemId() : name) + '\0' + block.model())
                .getBytes(StandardCharsets.UTF_8);
        if (bytes.length > 4096) {
            return (state + '\0' + block.itemId() + '\0' + block.model()).getBytes(StandardCharsets.UTF_8);
        }
        return bytes;
    }

    private void cacheAndSend(String state, UUID playerId, byte[] bytes) {
        replies.put(state, new CachedReply(bytes, System.nanoTime()));
        if (replies.size() > MAX_CACHE_SIZE) {
            replies.pollFirstEntry();
        }

        Player player = plugin.getServer().getPlayer(playerId);
        if (player != null && player.getListeningPluginChannels().contains(REPLY)) {
            player.sendPluginMessage(plugin, REPLY, bytes);
        }
    }

    record BlockName(Component component, String itemId, String model) {
    }

    private record CachedReply(byte[] bytes, long createdAt) {
    }

    private record PendingReply(UUID playerId, FutureTask<byte[]> encoding) {
    }
}
