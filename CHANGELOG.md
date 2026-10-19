## Create: Dragons Plus 1.11.4 Preview 3 for Minecraft 26.2

Restores library APIs that the NeoForge 1.21.1 release offers to add-ons and that Create: Central Kitchen needs. Nothing changes for players of Dragons Plus alone, and add-ons built against 1.11.4-p2 keep working.

### Added

* `RecipeConverter` with cached conversions, emptied on every data-pack reload.
* `PonderTagGroups` registration API for Ponder plugins (the grouped carousel in the tag screen is not ported yet).
* `CodeReference`, `ErrorMessages` and `FieldsNullabilityUnknownByDefault` utilities.

### Not restored

* `BlockFreezer`, `RuntimePackResources`, `CDPRegistrate`. See `MIGRATION.md`.

## Create: Dragons Plus 1.11.4 Preview 2 for Minecraft 26.2

First build for Minecraft 26.2 and Create Fly 6.0.9. This is the same library revision as the 1.21.11 Preview 2 release, rebuilt for 26.2; the public API is unchanged.

### Added

* Support for Minecraft 26.2 and Create Fly 6.0.9.

### Fixed

* Fixed dye fluids rendering white and identical across all sixteen colours. The greyscale fluid texture was drawn without its block tint.
* Fixed coloring catalysts silently staying empty, which left fan coloring recipes unable to find their catalyst.
* Fixed the mod failing to load on 26.2 through a stale access widener reference and a Minecraft version declared as an exact build rather than a range.

### Compatibility

* Swimming in this mod's fluids, and their camera fog while submerged, are restored on 26.2.
* Registrate transform methods, NeoForge render-layer queries, and external Flywheel types remain intentionally unsupported. See `MIGRATION.md` for direct replacements.
* This preview supersedes `1.11.4-p1`; published `p1` artifacts must not be overwritten.
