---
icon: link
---

# JadeNexo Bridge

{% hint style="warning" %}
**Version requirement:** This module is only available in NexoUtilities 1.4 and later.
{% endhint %}

#### Client-side add-on

[Jade-Nexo Addon (v1.0.0) — Download on GitHub](https://github.com/jcthegamer2024/Jade-Nexo-Addon/releases/tag/v1.0.0)

Jade-Nexo Addon is a client-side Fabric mod that must be installed alongside Jade in the client's `mods` folder. It uses the server-side JadeNexo Bridge provided by NexoUtilities to display Nexo custom block names and icons in Jade. The add-on does not replace Jade.

#### Setup

Set `modules.jade-nexo-bridge.enabled` to `true` in `plugins/NexoUtilities/config.yml` and run `/nexoutils reloadconfig`. Players must install both Jade and the Jade-Nexo Fabric add-on on their clients. Connected players may need to reconnect to discover the query channel.

#### Supported blocks

The bridge supplies names and icons directly from Nexo for custom note, string and chorus blocks, including FULL resource-pack obfuscation. Directional note blocks use the parent item's name and icon.

#### Testing

Look at each supported block type and a rotated note block in Jade. Repeat with a FULL-obfuscated pack to check obfuscation support.
