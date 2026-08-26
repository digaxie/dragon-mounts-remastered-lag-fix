# Changelog

All notable changes to Dragon Mounts Remastered Lag Fix are documented here.

## [1.0.0] - 2026-08-26

### Added

- Server-only lifecycle companion for DMR 1.9.2 on Minecraft 1.21.1 and NeoForge
  21.1.247.
- Reload-time rebuilding of DMR registry mirrors, dynamic advancements, loot pools, and
  configuration-sensitive recipes.
- Mixins that remove the global DMR rebuild from player joins while preserving normal
  clientbound synchronization.
- JUnit build-contract coverage and three dedicated-server GameTests.
- Reproducible Gradle build with an automatically downloaded, SHA-256-verified upstream
  dependency.
- GitHub Actions build, GameTest, artifact, and tagged-release automation.
