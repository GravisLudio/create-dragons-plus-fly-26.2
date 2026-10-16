# Migrating add-ons to Create: Dragons Plus for Create-Fly 1.21.11

This release keeps the `plus.dragons.createdragonsplus` package root, the `create_dragons_plus` namespace, registry and recipe IDs, and the Maven group. It does not provide binary compatibility with the NeoForge 1.21.1 artifact and does not convert NeoForge TOML files or worlds.

## Build coordinates

Use Java 21, Mojang official mappings, Fabric Loader `0.18.4` or newer, Fabric API `0.141.3+1.21.11` or newer, and Create-Fly `>=6.0.9-5 <6.1.0`.

```groovy
modImplementation("plus.dragons.createdragonsplus:create-dragons-plus-fly-1.21.11:${version}")
```

Create-Fly and Fabric API are exposed to consumers by the library publication.

## Registration

- Registrate and `CDPRegistrate` builders are gone. Register vanilla objects directly during Fabric initialization and Create-owned registry values directly in `CreateRegistries`.
- `CDPRegistryEntry<T>` remains as a lightweight handle with `get()` and `getId()`.
- `CDPFluidEntry<T>` retains `get()`, `getId()`, `getSource()`, `getFlowing()`, `getBucket()`, and `getBlock()`.
- Blocks and fluids created by this library receive registry keys before construction and are registered by the `create_plugin` bootstrap entrypoint.

## Early dye variants

Implement `CreateDragonsPlusPlugin` and expose it through the `create_dragons_plus` Fabric entrypoint. Registration happens before CDP constructs blocks and fluids. Providers run in ascending mod-ID order; duplicate IDs fail immediately, and mutation after bootstrap is not supported.

```java
public final class MyPlugin implements CreateDragonsPlusPlugin {
    @Override
    public void registerDyeVariants(DyeVariantRegistry.Builder registry) {
        registry.add(myVariant);
    }
}
```

## Platform type replacements

| Previous NeoForge/API type | Fabric/Create-Fly replacement |
| --- | --- |
| `ResourceLocation` in public signatures | `net.minecraft.resources.Identifier` |
| NeoForge fluid handlers and `FluidStack` | Fabric Transfer transactions/storage views and `com.zurrtum.create.infrastructure.fluids.FluidStack` where a Create stack is required |
| 1,000 mB fluid units | 81,000 units per bucket (`FluidUnits.BUCKET`) |
| `BlockCapability` | Fabric `BlockApiLookup` |
| NeoForge event bus event | Fabric `Event` |
| entity persistent-data compound | Fabric Data Attachments |
| NeoForge recipe/data conditions | Fabric `ResourceCondition` and `fabric:load_conditions` |

A quarter bucket is `20,250` units. Automatic bulk coloring consumes `ceil(bucket / 32)`, currently `2,532` units.

## Public hooks

- Register non-Create block-entity behaviour providers with `CDPCapabilities.BEHAVIOUR_PROVIDER.registerForBlockEntity(...)`. Existing Create calls to `BlockEntityBehaviour.get(...)` can then discover the provider.
- Register dynamic recipe changes with `UpdateRecipesEvent.EVENT.register(listener)`. Recipe keys use `ResourceKey<Recipe<?>>`; the event rebuilds the 1.21.11 `RecipeMap` after tag reload.
- `BaseRecipeBuilder.withCondition(...)` accepts a Fabric `ResourceCondition`.
- Fluid inventories use `FluidStorage.ITEM`, `FluidStorage.SIDED`, and Fabric Transfer transactions.

## Blaze machine foundations

The following source-level extension points are available again under their original package names:

- `BlazeBlock<T extends BlazeBlockEntity>`
- `BlazeBlockEntity`
- `BlazeMovementBehaviour`
- client-only `BlazeBlockRenderer<T>` and `BlazeBlockVisual<T>`

`BlazeBlock` and `BlazeBlockEntity` remain in the common source set. The renderer and Visual keep their historical Java package for easier source migration, but are published from the Fabric client source set and must only be imported by downstream client code.

### Hat and goggles models

Common block entities can no longer return a Flywheel `PartialModel`. Register models during downstream client initialization instead:

```java
BlazeRenderModels.register(
        MY_BLAZE_BLOCK.get(),
        BlazeRenderModelProvider.hat(context ->
                context.heatLevel().isAtLeast(HeatLevel.FADING)
                        ? MyPartialModels.HAT
                        : MyPartialModels.SMALL_HAT));
```

Create every referenced `PartialModel` before Minecraft resolves models. The same provider is queried by the normal renderer, Flywheel Visual, and contraption renderer.

### Render-state subclasses

Minecraft 1.21.11 no longer calls `renderSafe(...)`. Extend `BlazeBlockRenderer<T>`, capture immutable client state from `extractAdditionalRenderState(...)`, and submit it from `submitBeforeBlaze(...)` or `submitAfterBlaze(...)`.

When a downstream Visual renders the Blaze geometry but a vanilla renderer still submits books or held items, call the protected constructor with `true`:

```java
public MyBlazeRenderer(BlockEntityRendererProvider.Context context) {
    super(context, true);
}
```

This suppresses only the base Blaze geometry while Create-Fly visualization is active; additional render-state hooks still run.

`PartialModelBlockEntityRenderer` is not restored. Its old method signature depended on NeoForge `ChunkRenderTypeSet` and `ModelData`; the new renderer uses Create-Fly's explicit moving-block render types.

### Contraption rendering

Keep one `BlazeMovementBehaviour` instance in common registration, then attach its renderer from the downstream client initializer:

```java
BlazeMovementRenderBehaviour.attachTo(MY_BLAZE_MOVEMENT);
```

Until the client attachment is installed, block-entity rendering remains enabled as a fallback.

## Stress configuration

`StressConfig` continues to be a nestable Create-Fly `ConfigBase`, but it no longer returns Registrate transforms. Create one long-lived instance, assign defaults after blocks are registered and before the config tree is built, then reuse that instance whenever the server config reloads:

```java
public static final MyStressConfig STRESS = new MyStressConfig();

// CreateRegisterPlugin block bootstrap
Block machine = Registry.register(BuiltInRegistries.BLOCK, id("machine"), new MachineBlock(properties));
STRESS.setImpact(machine, 4.0);

// Server config tree
public final MyStressConfig stressValues = nested(0, () -> MyConfigs.STRESS, "Stress values");
```

Defaults can also be registered before the block exists with `setImpact(Identifier, double)` and `setCapacity(Identifier, double)`. IDs must use the config owner's namespace. Duplicate entries, negative or non-finite values, and registrations after the first config build fail immediately.

The old call below has no Fabric replacement and must be removed:

```java
.transform(stress.setImpact(4.0))
```

## Configuration and data packs

Configuration is JSON under `config/create_dragons_plus/{common,server,client}.json`. NeoForge TOML is intentionally ignored.

Coloring catalyst maps keep their existing resource paths and `{ "replace": ..., "values": ... }` shape. Values may be direct IDs or `#tags`; higher-priority resource packs override lower-priority packs. Invalid entries are logged and skipped. Resolved maps are synchronized on login and rebroadcast after `/reload`.

Generated conditional resources use `fabric:load_conditions`. A shipped data pack must not contain `neoforge:` conditions.

## Client-only APIs

JEI, Ponder scenes, Blaze renderers and Visuals, partial models, fluid render handlers, fog handling, and client configuration are in the Fabric client source set. Do not reference those packages from common/server initialization code.

## Restored add-on APIs (1.11.4-p3)

These classes exist in the NeoForge 1.21.1 release and were missing from the Create-Fly builds. They keep their package names.

- `common.recipe.RecipeConverter` converts one recipe into another and caches the result. `cached(...)` is unchanged. The NeoForge build subscribed to `AddReloadListenerEvent`; here Dragons Plus installs one reload listener from its own initializer (`RecipeConverter.register()`), so add-ons only call `cached(...)`. `RecipeConverter.invalidateAll()` empties every cache on demand.
- `client.ponder.PonderTagGroups` (client source set) lets a `PonderPlugin` collect tag entries into groups from `registerTags`: `registerGroup`, `addToGroup(helper, tag, group).add/addHidden(...)`. Registration is bracketed by a client mixin on `PonderIndex.registerAll`. **The Ponder tag screen does not collapse grouped entries yet**: the carousel button and tooltip of the NeoForge build still have to be ported to the 26.2 GUI, so every member is shown as an ordinary entry. Members are still registered with their native Ponder tag, so nothing is lost.
- `util.CodeReference`, `util.ErrorMessages` and `util.FieldsNullabilityUnknownByDefault`.

Not restored: `BlockFreezer`/`CDPBlockFreezers`/`FreezeCondition` (only Brewin' and Chewin' uses them), `RuntimePackResources` and `CDPRegistrate` (Registrate does not exist in Create-Fly; runtime tags become ordinary data).

## Disabled integrations

The seven old integrations are not included in this release. They can return after their Fabric 1.21.11 dependencies are available and each integration is migrated independently. Dependency-free soft tags such as `c:quicksands` remain valid.
