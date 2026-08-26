# Dragon Mounts Remastered Lag Fix

Dragon Mounts Remastered Lag Fix (DMR Lag Fix) is an unofficial, server-only NeoForge
companion for Dragon Mounts Remastered (DMR). It moves DMR's derived datapack state out of
the player-join path and into the server resource-reload lifecycle, preventing the long
main-thread stall caused by rebuilding every advancement when a player connects.

The original DMR JAR stays unmodified. Clients use the normal DMR installation and do
not install this companion.

## Compatibility

| Component | Required version |
| --- | --- |
| Minecraft | `1.21.1` |
| NeoForge | `21.1.247` |
| Dragon Mounts Remastered | `1.9.2` |
| GeckoLib | `4.6+` (tested with `4.7.5.1`) |
| Java | `21` |

This version is intentionally pinned. The supported upstream DMR JAR has SHA-256:

```text
B5B2ECB44C07FB3DB7CA5E3857E215E6A603E440D1F8BC2B5090A91133911C35
```

## Installation

Install these on the dedicated server:

- the original `Dragon Mounts Remastered-1.21.1-1.9.2.jar`;
- DMR's normal GeckoLib dependency;
- `dmr-lag-fix.jar` from this repository's Releases page.

Clients keep DMR and its normal client dependencies, but do not need `dmr-lag-fix.jar`.
Do not combine this companion with a replacement or patched DMR fork that implements the
same fix.

## What changes

- Breed, armor, breath, and hybrid registry mirrors are rebuilt during resource reload.
- Dynamic egg, hatch, and hybrid advancements are generated once per reload and inserted
  into the staged advancement manager in one batch.
- DMR-derived loot pools and the configuration-sensitive blank-egg recipe are applied at
  server startup and reload.
- The legacy server-side `DataPackHandler.run` call is neutralized, so player joins do not
  invoke `PlayerAdvancements.reload` for every player.
- The empty DMR sync payload is ignored only when it arrives serverbound. DMR's original
  payload registration and clientbound behavior remain unchanged.

See [Architecture](docs/ARCHITECTURE.md) for the lifecycle and Mixin boundaries.

## Build from source

The repository includes its own Gradle wrapper. A clean build automatically downloads the
exact official DMR 1.9.2 artifact from Modrinth and verifies its SHA-256 before compiling.
The upstream JAR is used only as a local build/runtime dependency and is never bundled in
the companion.

```bash
./gradlew clean build --no-daemon
```

On Windows:

```powershell
.\gradlew.bat clean build --no-daemon
```

To use an already downloaded upstream JAR instead, pass its path explicitly. It must have
the supported checksum.

```powershell
.\gradlew.bat clean build --no-daemon -PdmrJar="C:\path\to\Dragon Mounts Remastered-1.21.1-1.9.2.jar"
```

The production artifact is written to `build/libs/dmr-lag-fix.jar`.

## Tests

The regular build runs a JUnit contract test that verifies the upstream checksum, target
classes, method descriptors, and required Mixin configuration.

The dedicated GameTest suite exercises the real NeoForge lifecycle:

```bash
./gradlew runGameTestServer --no-daemon
```

It verifies that derived DMR state exists before a player joins, that the legacy join and
serverbound-packet paths are inert, and that a real datapack reload rebuilds current state.
GitHub Actions runs both test layers and uploads the thin companion JAR.

## Support boundaries

- This is a dedicated-server companion, not a client mod.
- Mod metadata requires the exact published version numbers. Required Mixins also fail
  fast if their target methods no longer match.
- The exact DMR checksum is enforced during builds. At runtime, NeoForge enforces the DMR
  version while the required Mixins guard bytecode compatibility; the server does not hash
  the installed DMR JAR on every startup.
- Report companion-specific problems with the bug report template. General DMR gameplay
  issues belong to the upstream project.

## License and attribution

This project is available under the
[PolyForm Noncommercial License 1.0.0](LICENSE.md). Portions of the dynamic advancement
builder are adapted from
[Dragon Mounts Remastered](https://github.com/Wyrmheart-Team/Dragon_Mounts_Remastered),
copyright (c) 2025 Wyrmheart Team. See [Third-party notices](THIRD_PARTY_NOTICES.md).

DMR Lag Fix is not affiliated with or endorsed by the Wyrmheart Team.
