# JadeNexo bridge

Set `modules.jade-nexo-bridge.enabled` to `true` in
`plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`.
Remove the standalone JadeNexoBridge jar if it was installed. Players keep
the JadeNexo Fabric add-on. Players already connected may need to reconnect
to discover the query channel.

The bridge supplies names and icons directly from Nexo for custom note,
string, and chorus blocks, including with FULL resource-pack obfuscation.
Directional note blocks use the parent item's name and icon.

To check the setup, look at each supported block type and a rotated note
block in Jade. For an obfuscation check, repeat with a FULL-obfuscated pack.
