package org.sylvarion.nexoutilities.jadenexo;

import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.messaging.StandardMessenger;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JadeNexoBridgeTest {
    private static final String QUERY = "jadenexo:block_query_v1";
    private static final String REPLY = "jadenexo:block_reply_v1";
    private static final String NOTE = "minecraft:note_block[instrument=harp,note=1,powered=false]";
    private final StandardMessenger messenger = new StandardMessenger();
    private final Server server = mock(Server.class);
    private final Plugin plugin = mock(Plugin.class);
    private final BukkitScheduler scheduler = mock(BukkitScheduler.class);
    private final BukkitTask deliveryTask = mock(BukkitTask.class);
    private final ArrayDeque<Runnable> encodings = new ArrayDeque<>();
    private final JadeNexoBridge bridge = new JadeNexoBridge(plugin, state ->
            new JadeNexoBridge.BlockName(Component.text("Pine\0 Log"), "pine_log", "forest:pine_log"));
    private Runnable deliver;

    @BeforeEach
    void setup() {
        when(plugin.getServer()).thenReturn(server);
        when(plugin.isEnabled()).thenReturn(true);
        when(server.getMessenger()).thenReturn(messenger);
        when(server.getPluginManager()).thenReturn(mock(PluginManager.class));
        when(server.getScheduler()).thenReturn(scheduler);
        when(scheduler.runTaskTimer(eq(plugin), any(Runnable.class), eq(1L), eq(1L))).thenAnswer(call -> {
            deliver = call.getArgument(1);
            return deliveryTask;
        });
        when(scheduler.runTaskAsynchronously(eq(plugin), any(Runnable.class))).thenAnswer(call -> {
            encodings.add(call.getArgument(1));
            return mock(BukkitTask.class);
        });
    }

    @Test
    void registersChannelsServesWireFormatAndSharesCachedReply() {
        assertFalse(messenger.isIncomingChannelRegistered(plugin, QUERY));
        assertFalse(messenger.isOutgoingChannelRegistered(plugin, REPLY));
        bridge.start();
        assertTrue(messenger.isIncomingChannelRegistered(plugin, QUERY));
        assertTrue(messenger.isOutgoingChannelRegistered(plugin, REPLY));

        Player first = newPlayer();
        query(first, NOTE);
        assertEquals(1, encodings.size());
        verify(first, never()).sendPluginMessage(any(), anyString(), any());
        encodings.remove().run();
        deliver.run();
        byte[] reply = bytes(NOTE + "\0Pine Log\0forest:pine_log");
        verify(first).sendPluginMessage(plugin, REPLY, reply);

        Player second = newPlayer();
        query(second, NOTE);
        assertTrue(encodings.isEmpty());
        verify(second).sendPluginMessage(plugin, REPLY, reply);

        bridge.stop();
        assertFalse(messenger.isIncomingChannelRegistered(plugin, QUERY));
        assertFalse(messenger.isOutgoingChannelRegistered(plugin, REPLY));
        verify(deliveryTask).cancel();
        bridge.start();
        query(second, NOTE);
        assertEquals(1, encodings.size());
        Runnable pending = encodings.remove();
        bridge.stop();
        assertTrue(((Future<?>) pending).isCancelled());
        pending.run();
        deliver.run();
        verify(second, times(1)).sendPluginMessage(plugin, REPLY, reply);
    }

    @Test
    void onlyQueriesCarpentryCarriersWhilePluginIsEnabled() {
        bridge.start();
        String stairs = "minecraft:waxed_cut_copper_stairs[facing=east,half=top,shape=straight,waterlogged=false]";
        query(newPlayer(), stairs);
        assertTrue(encodings.isEmpty());
        when(server.getPluginManager().isPluginEnabled("Carpentry")).thenReturn(true);
        query(newPlayer(), stairs.replace("waxed_", ""));
        query(newPlayer(), "minecraft:waxed_copper_bulb[lit=false,powered=false]");
        assertTrue(encodings.isEmpty());
        query(newPlayer(), stairs);
        encodings.remove().run();
        deliver.run();
        query(newPlayer(), "minecraft:waxed_weathered_copper_grate[waterlogged=false]");
        query(newPlayer(), "minecraft:waxed_oxidized_lightning_rod[facing=up,powered=false,waterlogged=false]");
        assertEquals(2, encodings.size());
        when(server.getPluginManager().isPluginEnabled("Carpentry")).thenReturn(false);
        Player player = newPlayer();
        query(player, stairs);
        verify(player, never()).sendPluginMessage(any(), anyString(), any());
        bridge.stop();
    }

    @Test
    void capsUncachedLookupsPerTickAndPendingEncodingsAcrossPlayers() {
        bridge.start();
        for (int tick = 0; tick < 9; tick++) {
            when(server.getCurrentTick()).thenReturn(tick);
            for (int attempt = 0; attempt < 5; attempt++) {
                int slot = tick * 5 + attempt;
                query(newPlayer(), NOTE.replace("note=1", "note=" + slot));
            }
            assertEquals(Math.min((tick + 1) * 4, 32), encodings.size());
        }
        bridge.stop();
    }

    @Test
    void encodesMissingItemsAndFallsBackToIdForOversizeNames() {
        assertArrayEquals(bytes(NOTE + "\0\0"),
                JadeNexoBridge.encodeReply(NOTE, new JadeNexoBridge.BlockName(null, "", "")));
        assertArrayEquals(bytes(NOTE + "\0pine_log\0forest:pine_log"), JadeNexoBridge.encodeReply(NOTE,
                new JadeNexoBridge.BlockName(Component.text("è".repeat(4096)), "pine_log", "forest:pine_log")));
    }

    private Player newPlayer() {
        Player player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(player.getListeningPluginChannels()).thenReturn(Set.of(REPLY));
        when(server.getPlayer(id)).thenReturn(player);
        return player;
    }

    private void query(Player player, String state) {
        messenger.dispatchIncomingMessage(player, QUERY, bytes(state));
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
