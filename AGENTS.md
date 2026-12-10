# GitBook Documentation Maintenance

NexoUtilities uses GitBook Git Sync to maintain its official documentation as
part of the UEIA Docs website.

## Repository integration

- Repository: `jcthegamer2024/NexoUtilities`
- Synchronised branch: `main`
- Documentation directory: `docs/`
- Synchronisation is bidirectional between GitBook and GitHub.
- GitBook handles synchronisation automatically. Do not implement a separate
  publishing system, GitHub Action or GitBook API integration.

## Automatic documentation maintenance

Review and update documentation as part of the same task whenever implementing,
modifying or removing user-facing functionality. This includes features and
modules, commands and subcommands, permission nodes, configuration options and
defaults, Nexo item mechanics, dependencies and integrations, compatibility for
Minecraft, Paper, Nexo and Java, installation and upgrade requirements, known
limitations, breaking changes and user-facing behaviour.

Document the current implementation. Internal refactoring requires documentation
changes only if it affects users.

## Documentation structure and formatting

Preserve the existing GitBook structure and the formatting style inspired by
the NexoMC documentation.

- Maintain dedicated module pages and add separate pages for substantial new
  features where appropriate.
- Update `SUMMARY.md` whenever pages are added, removed, renamed or reorganised.
- Preserve GitBook frontmatter, page icons, navigation, internal links, assets
  and supported Markdown extensions.
- Use clear headings, concise explanations, examples and tables where appropriate.
  Write in British English.
- Include setup, dependencies and configuration requirements for each module.
  Use syntax-highlighted YAML blocks and identify required and optional fields.
- Document relevant reload commands and restart requirements.
- Keep the documentation in its existing pages. `docs/README.md` is the GitBook
  overview, and the repository root `README.md` is the project README.

## Accuracy and validation

Before completing a development task:

1. Check whether the change affects existing documentation.
2. Inspect the implementation and configuration defaults.
3. Update the affected pages alongside the code changes.
4. Verify command names, permission nodes and configuration paths.
5. Validate YAML examples against supported functionality.
6. Check internal links and `SUMMARY.md` navigation.
7. Update references to removed or deprecated functionality.
8. Label verified compatibility, untested combinations and known limitations
   accurately. Report only test results that were observed.

## Git Sync workflow

GitBook and GitHub both serve as documentation editing sources.

- Check for incoming GitBook changes before editing documentation.
- Preserve existing edits and review conflicts carefully.
- Include relevant documentation changes alongside the corresponding code.
- Follow the existing commit and push workflow. Push only with user
  authorisation. Avoid force-pushes, history rewrites and destructive automatic
  conflict resolution.

Once changes reach `main`, GitBook synchronises the documentation automatically.

## Private development instructions

- Limit the public root `AGENTS.md` to GitBook documentation maintenance and
  synchronisation guidance. Preserve existing GitBook-generated instructions.
- Keep private guidance in a local, ignored `AGENTS.override.md`. Include these
  documentation requirements there because Codex prioritises the override.
- Check whether private files are already tracked before relying on ignore rules.
  Never commit private instructions, personal information, credentials or
  local environment details.
- Preserve private guidance and Git history unless the user explicitly
  authorises deletion or rewriting.

<!-- gitbook-agent-instructions:start -->

## GitBook Documentation Editing

This repository contains documentation synced with GitBook via Git Sync.

Before editing GitBook-synced Markdown, YAML, or asset files, make sure the GitBook skill is available and up to date in your local agent environment. Prefer installing or updating it with:

```bash
npx skills add gitbookio/gitbook-skills
```

This command may add or update local agent skill files. Use them only as local agent instructions; do not commit those installed skill files or any tool-generated agent configuration unless the user explicitly asks for it.

If `npx` is unavailable, load the skill from:

https://gitbook.com/docs/skill.md

When making changes, preserve GitBook sync metadata such as frontmatter, `SUMMARY.md`, `gitbook-docs.yaml`, `.gitbook/`, and asset links unless the requested edit explicitly requires changing them.

<!-- gitbook-agent-instructions:end -->
