# Commands and permissions

Players and the server console can run these commands. Permissions default
to operators. Tab completion shows subcommands available to the sender.

| Command | Permission | What it does |
| --- | --- | --- |
| `/nexoutils noteblocks` | `nexoutils.command.noteblocks` | Reports note block slot usage. |
| `/nexoutils chorusblocks` | `nexoutils.command.chorusblocks` | Reports chorus block slot usage. |
| `/nexoutils stringblocks` | `nexoutils.command.stringblocks` | Reports string block slot usage. |
| `/nexoutils allblocks` | `nexoutils.command.allblocks` | Reports all three types in note, chorus, string order. |
| `/nexoutils reloadconfig` | `nexoutils.command.reloadconfig` | Validates the NexoUtilities config and applies module toggles. |

## Allocation reports

Each report reads Nexo's live registry and shows used, total, and free
slots. A slot represents an allocated block-state variation. Placing more
copies of an existing custom block leaves the count unchanged. Registered
directional variants count toward the total.

`allblocks` has its own permission. It grants access to the combined report,
and each individual report requires its own permission. If one registry is
unavailable, the combined report continues with the remaining types.

## Config reload

`/nexoutils reloadconfig` reads `plugins/NexoUtilities/config.yml`. Nexo item
and resource-pack changes use `/nexo reload all`.
