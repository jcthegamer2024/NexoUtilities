---
icon: terminal
---

# Commands and Permissions

Players and console can run these commands. Permissions default to operators. Tab completion shows available subcommands.

| Command                   | Permission                       | Purpose                                            |
| ------------------------- | -------------------------------- | -------------------------------------------------- |
| `/nexoutils noteblocks`   | `nexoutils.command.noteblocks`   | Note block usage                                   |
| `/nexoutils chorusblocks` | `nexoutils.command.chorusblocks` | Chorus block usage                                 |
| `/nexoutils stringblocks` | `nexoutils.command.stringblocks` | String block usage                                 |
| `/nexoutils allblocks`    | `nexoutils.command.allblocks`    | Combined report in note, chorus, string order      |
| `/nexoutils reloadconfig` | `nexoutils.command.reloadconfig` | Validates configuration and applies module toggles |

`allblocks` has its own permission; each individual report requires its own permission. `/nexoutils reloadconfig` reads `plugins/NexoUtilities/config.yml`. Nexo item and resource-pack changes use `/nexo reload all`.
