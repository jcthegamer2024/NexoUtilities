package org.sylvarion.nexoutilities.carpentry;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CarpentryModelOverridesTest {
    private final Plugin plugin = mock(Plugin.class);
    private final PluginManager plugins = mock(PluginManager.class);

    @Test
    void disabledModuleDoesNotRegisterOrLookUpCarpentry() {
        assertNull(CarpentryModelOverrides.update(plugin, null, false));
        verifyNoInteractions(plugin, plugins);
    }

    @Test
    void absentCarpentryDoesNotRegister() {
        var server = mock(Server.class);
        var logger = mock(Logger.class);
        when(plugin.getServer()).thenReturn(server);
        when(server.getPluginManager()).thenReturn(plugins);
        when(plugin.getLogger()).thenReturn(logger);

        assertNull(CarpentryModelOverrides.update(plugin, null, true));
        verify(plugins).isPluginEnabled("Carpentry");
        verifyNoMoreInteractions(plugins);
        verify(logger).warning(contains("Carpentry is unavailable"));
    }
}
