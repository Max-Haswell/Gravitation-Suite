# Gravitation Suite for Minecraft 1.7.10

Configured release version: **v2.0.33**. Download published client and server jars from [GitHub Releases](https://github.com/Max-Haswell/Gravitation-Suite/releases). Increment the patch version for each subsequent release.

With JDK 8 installed, run `bash gradlew setupDecompWorkspace build` (Windows: `gradlew.bat setupDecompWorkspace build`) to initialize the Minecraft 1.7.10 Forge workspace and create/reobfuscate both jars in `build/libs`:

- `Gravitation.Suite-v2.0.33-client.jar` — no EventHelper integration or runtime requirement.
- `Gravitation.Suite-v2.0.33-server.jar` — server-side protection integration; requires EventHelper installed separately on the server.

For multiplayer, use the client jar on players and the server jar on the server. Do not install both variants together: they share the `GraviSuite` mod ID. The release workflow publishes both jars for stable `vX.Y.Z` tags, with a commit-linked **«Внесённые изменения»** table. Release descriptions must be in Russian: use a Russian commit subject or add a single-line `Release-Note-RU: ...` commit trailer. The workflow rejects entries without Cyrillic text. Prerelease versions are rejected by the build.

## Fork dependencies

Every compilation checks the latest published GitHub Release of both project forks:

- [EventHelper](https://github.com/Max-Haswell/EventHelper): the build uses a development (MCP-named) JAR. If the latest release does not publish one, the build downloads that release's source archive and builds its `devJar` task. It is added only to server compilation and is never bundled.
- [Industrial-Craft-2](https://github.com/Max-Haswell/Industrial-Craft-2): the build downloads the latest release's `-dev.jar` for client and server compilation. It is never bundled.

The exact release tags and resolved artifacts are printed in the Gradle log and cached under `build/fork-dependencies/`; the cache is refreshed against GitHub on every build. A network connection to GitHub is required. No fixed local copies of EventHelper or IC2 are used.

GraviSuite's base classes and assets are compiled from the project's own source/resource tree (`src/common`, `src/server`, `src/client`, and `src/shared`). The old GraviSuite 2.0.3 binary is no longer used during compilation or copied into release jars.
