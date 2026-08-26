# Architecture

DMR Lag Fix keeps the original DMR JAR and packet registration intact. It changes only the
server lifecycle boundary at which DMR-derived state is rebuilt.

## Event flow

```mermaid
flowchart TD
    A[Server resource reload] --> B[AddReloadListenerEvent]
    B --> C[Rebuild breed, armor, breath, and hybrid mirrors]
    C --> D[Generate dynamic advancements once]
    D --> E[Replace staged advancement map and tree once]
    E --> F[Apply DMR loot and recipe state]

    J[Player joins] --> K[DMR OnDatapackSyncEvent]
    K --> L[DataPackHandler.run on ServerLevel]
    L --> M[Mixin cancels legacy global rebuild]
    M --> N[Join continues without PlayerAdvancements.reload]
```

## Mixin boundaries

- `DataPackHandlerMixin` cancels `DataPackHandler.run(LevelAccessor)` only for a
  `ServerLevel`. Client-side behavior remains available.
- `LootTableInjectMixin` disables DMR's legacy loot-load handler because loot state is
  rebuilt idempotently against staged or live reload registries.
- `SyncDataPackPacketMixin` cancels the original empty sync packet only when the flow is
  serverbound. It does not replace DMR's payload type or registration.
- `ServerAdvancementManagerAccessor` provides the minimal map access needed to merge all
  dynamic advancements in one operation and rebuild the advancement tree once.

All injections are required (`defaultRequire = 1`), so an incompatible target fails during
startup instead of silently reintroducing the join-time rebuild.

## Lifecycle ownership

`DmrReloadLifecycle` owns derived server state:

1. Registry mirrors are rebuilt in armor, breath, breed, then hybrid order.
2. `DynamicAdvancementInstaller` creates the same dynamic DMR IDs and merges them with the
   staged advancement manager without reloading any player's progress.
3. `DmrLootInjector` replaces named pools idempotently, preventing duplicates across
   reloads.
4. The blank-egg recipe is filtered only when the loaded server configuration disables it.

The initial loot and recipe pass runs at `ServerAboutToStartEvent`, after server config is
available and before world startup. Later datapack reloads update the staged resources in
the reload listener.

## Distribution safety

The companion registers no payloads and bundles no upstream classes. The build treats the
official DMR JAR as `compileOnly` plus development/test runtime input, verifies its SHA-256,
and produces a thin JAR containing only companion code and metadata.
