# Gravitation Suite for Minecraft 1.7.10

Stable release: **v2.0.12**. Download the client and server jars from [GitHub Releases](https://github.com/Max-Haswell/Gravitation-Suite/releases). Every subsequent change must increment the patch version.

`bash gradlew setupDecompWorkspace build` (Windows: `gradlew.bat setupDecompWorkspace build`) initializes the Minecraft 1.7.10 Forge workspace, then creates and reobfuscates both release jars in `build/libs`:

- `Gravitation.Suite-v2.0.12-client.jar` — no EventHelper integration or runtime requirement.
- `Gravitation.Suite-v2.0.12-server.jar` — server-side protection integration; requires EventHelper installed separately on the server.

For multiplayer, use the client jar on players and the server jar on the server. Do not install both variants together: they share the `GraviSuite` mod ID. The release workflow builds both jars and publishes them to GitHub Releases for stable `vX.Y.Z` tags. Each release description includes a commit-linked **«Внесённые изменения»** table. Prerelease versions are rejected by the build.

The EventHelper source jar is only added to the server compile/runtime classpath and is never bundled. Client and server variants share the translated item, block, and message resources.
