---
icon: link
---

# JadeNexo Bridge

{% hint style="warning" %}
**Version requirement:** This module is only available in NexoUtilities 1.4 and later.
{% endhint %}

#### Setup

Set `modules.jade-nexo-bridge.enabled` to `true` in `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. Players retain the Jade-Nexo Fabric add-on. Connected players may need to reconnect to discover the query channel.

#### Supported blocks

The bridge supplies names and icons directly from Nexo for custom note, string and chorus blocks, including FULL resource-pack obfuscation. Directional note blocks use the parent item's name and icon.

#### Testing

Look at each supported block type and a rotated note block in Jade. Repeat with a FULL-obfuscated pack to check obfuscation support.
