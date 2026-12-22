# AGENTS.md

Guidance for AI coding agents (and humans) working in this repository.
`CLAUDE.md` imports this file, so put shared guidance here.

## What this is

WesterosTools adds WorldEdit-based build tools for WesterosBlocks: a block
data cycler, Chisel/Sculpt, Extrude and Paint. They swap a block for another
variant of the same material (stair, slab, wall and so on) or change its
state, with WorldEdit undo. Mod id `westerostools`; runs on client and
server, WorldEdit is needed on the server only.

How it works:

- `/wctool <tool>` binds a tool to the held item
  (`commands/WCTOOLCommand.java`); the same tools also exist as items in a
  creative tab (`item/ModItems`, `ToolItem`). Each tool is a WorldEdit
  double-action tool in `tools/` (`Paint`, `Extrude`, `BlockDataCycler`,
  `chisel/Chisel` with the `ChiselTransitions` and `SculptTransitions`
  tables).
- Tools look up which block set a block belongs to from `blocksets.json`.
  WesterosBlocks exports that file when `exportBlockDefinitions` is on;
  `config/westerostools/blocksets.json` and `custom_states.json` can be used
  instead (see README).
- All WorldEdit calls go through `WorldEditBridge` and `WorldEditToolDispatcher`
  so a client without WorldEdit can still load the mod. Keep WorldEdit types
  out of the main entrypoint and item classes.
- Permissions are WorldEdit permission nodes `westerostools.<tool>`.
  Mojang mappings. Version: `mod_version` in `gradle.properties`.

## Docs and links

Read these before changing behaviour:

- `README.md` in this repo: every command, click action, config file and
  variant name.
- Modrinth: https://modrinth.com/mod/westerostools (unlisted)
- Original repo this forks: https://github.com/emoticone11/WesterosTools
- WesterosBlocks (the blocks these tools edit): https://github.com/WesterosCraft/WesterosBlocks
  and its wiki: https://github.com/WesterosCraft/WesterosBlocks/wiki
- WorldEdit docs and API: https://worldedit.enginehub.org/en/latest/,
  https://worldedit.enginehub.org/en/latest/api/
- FAWE documentation (the server runs FAWE-Fabric): https://intellectualsites.github.io/fastasyncworldedit-documentation/
- Fabric docs for 1.21.1: https://docs.fabricmc.net/1.21.1/develop/

There is no GitHub wiki for this repo.

## Working rules

- Work on branch `fabric-1.21.1` of github.com/WesterosCraft/WesterosTools
  (`origin`). Ask Jacob before pushing.
- Don't bump the version until Jacob says to deploy this mod to Modrinth. Until
  then, keep working on the same unreleased version. Never reuse a released
  version.
- Test on the local dev server before any release.
