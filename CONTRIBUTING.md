# Contributing

Thanks for helping improve DMR Lag Fix.

## Compatibility scope

Changes must preserve the server-only companion architecture and the exact supported
combination of Minecraft 1.21.1, NeoForge 21.1.247, and DMR 1.9.2 unless a dedicated
compatibility update is being proposed.

Do not commit or redistribute the upstream DMR JAR. The Gradle build downloads the official
artifact into the ignored `build/` directory and verifies its checksum.

## Development setup

1. Install Java 21.
2. Clone the repository.
3. Run `./gradlew clean build --no-daemon`.
4. Run `./gradlew runGameTestServer --no-daemon`.

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Pull requests

- Explain the lifecycle or compatibility behavior being changed.
- Add or update tests for join, reload, advancement, loot, recipe, or packet behavior.
- Keep client-only code and companion network payloads out of the production artifact.
- Confirm that the production JAR does not contain DMR, GeckoLib, Minecraft, NeoForge, or
  test classes.
- Keep adapted upstream code and notices compatible with the PolyForm Noncommercial
  License 1.0.0.

Bug fixes should target the root lifecycle issue instead of disabling dragon features.
