# CrynaUnlimitedTags 2.0.4

Independent starter implementation inspired by the feature categories visible in the supplied UnlimitedNameTags 2.0.3 plugin metadata. This is not a clone of its proprietary implementation.

## Build
Requires Maven and JDK 25 for the included GitHub Actions workflow. The project compiles against Paper API 1.21.4 and uses Java 21 bytecode for broad runtime compatibility.

Run:
```bash
mvn clean package
```
Output: `target/CrynaUnlimitedTags-2.0.4.jar`

## Install
1. Install Paper 1.21.4 or newer.
2. Put the JAR in `plugins/`.
3. Restart the server.
4. Edit `plugins/CrynaUnlimitedTags/config.yml`.
5. Run `/cut reload`.

## Commands
- `/cut reload` — reload config (cut.admin)
- `/cut set <player> <prefix> [suffix]` — set a temporary custom tag (cut.admin); use underscores for spaces.
- `/cut clear <player>` — clear custom tag (cut.admin)
- `/cut hide` and `/cut show` — hide/show your own nametag (cut.use)

## Current scope and compatibility
This first source package implements permission-priority groups, configurable MiniMessage prefix/suffix, per-player temporary overrides, reload, and self hide/show using Bukkit scoreboard teams. It does **not** yet implement the full feature set of UnlimitedNameTags 2.0.3 (for example packet-level display types, animations, advanced visibility conditions, integrations, and Folia scheduling). It is not verified for Minecraft 26.4. The included API target is Paper 1.21.4; test separately on each newer server release before production use.
