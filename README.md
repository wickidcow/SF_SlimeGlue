# SF_SlimeGlue

**SF_SlimeGlue** is the Slimefun Legacy-maintained fork of [Xzavier0722/SlimeGlue](https://github.com/Xzavier0722/SlimeGlue). It keeps SlimeGlue's original compatibility fixes while targeting modern Slimefun Legacy servers on Paper/Purpur 26.2 and Minecraft 1.21.11+.

This fork is maintained for the Slimefun Legacy ecosystem and is used on [AlbionMC.com](https://albionmc.com/).

See the [1.0.8 Cargo changes](docs/releases/1.0.8.md), [1.0.7 ODailyQuests checks](docs/releases/1.0.7.md), [1.0.6 ValhallaMMO checks](docs/releases/1.0.6.md) and [1.0.5 historical release notes](docs/releases/1.0.5.md).

## What SlimeGlue does

SlimeGlue bridges Slimefun automation and protection behavior with other plugins so Slimefun machines and Androids respect protections and special blocks created by those plugins.

For example, Cargo can move items between ordinary chests while leaving a player’s QuickShop-Hikari stock alone. Use `/slimeglue status` to see which integrations are running.

Land claims and region permissions are managed by the server’s protection plugins. SlimeGlue does not enforce claim boundaries on automated Cargo routes. Verify guest access and the physical reach of public Cargo networks before opening a server.

## Supported integrations

- **ODailyQuests** filters recycled Slimefun pickups and ineligible crafts before they award progress.
- **ValhallaMMO** treats Block Placer output as placed blocks for mining XP and bonus drops.
- **KingdomsX** — prevents Slimefun Androids from breaking protected kingdom blocks, structures, and turrets.
- **Magic** — prevents Androids from breaking Magic fake blocks and avoids the related item-duplication behavior.
- **QuickShop / QuickShop-Hikari** — prevents Slimefun automation from breaking protected shop containers.
- **LockettePro** — prevents Androids from breaking LockettePro-protected blocks.

## Legacy target

- **Primary Slimefun:** [Slimefun Legacy](https://github.com/wickidcow/Slimefun-Legacy)
- **Minecraft:** 1.21.11+
- **Server:** Paper/Purpur 26.2+
- **Build JDK:** 25
- **Plugin bytecode:** Java 21
- **SlimefunCompLib:** `b7a2bd8`, kept aligned with Slimefun Legacy

The plugin keeps the normal plugin name `SlimeGlue` so Slimefun Legacy's existing `loadBefore: SlimeGlue` integration continues to work.

## Building

```bash
./gradlew clean build
```

The finished server JAR is written to:

```text
build/libs/SF_SlimeGlue1.0.8.jar
```

GitHub Actions builds branches and pull requests. Publication requires an explicitly approved successful master build.

## Credits

SlimeGlue was created by **Xzavier0722**. This fork preserves the original source history, package structure, attribution, and MIT license while maintaining compatibility with Slimefun Legacy and current Paper environments.

Original project: [Xzavier0722/SlimeGlue](https://github.com/Xzavier0722/SlimeGlue)

Slimefun Legacy fork maintenance: **wickidcow**

## License

This project remains licensed under the **MIT License** from the original SlimeGlue project. See [`LICENSE`](LICENSE) for the complete license and original copyright notice.

## Disclaimer

This is an independent community project. It is not affiliated with or endorsed by Mojang Studios or Microsoft. Minecraft is a trademark of Microsoft Corporation.
