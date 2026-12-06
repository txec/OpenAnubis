<p align="center">
  <img src="assets/banner.png" alt="OpenAnubis" width="100%">
</p>

<p align="center">
  <strong>OpenAnubis</strong> — recovered source for Minecraft 1.21.11
</p>

<p align="center">
  <img alt="Minecraft 1.21.11" src="https://img.shields.io/badge/Minecraft-1.21.11-27272a?style=for-the-badge&labelColor=09090b">
  <img alt="Fabric Loader 0.20.1" src="https://img.shields.io/badge/Fabric_Loader-0.20.1-27272a?style=for-the-badge&labelColor=09090b">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-27272a?style=for-the-badge&logo=openjdk&logoColor=ffffff&labelColor=09090b">
  <img alt="License GPL-3.0-only" src="https://img.shields.io/badge/License-GPL--3.0--only-27272a?style=for-the-badge&labelColor=09090b">
</p>

<p align="center">
  <img src="assets/divider.png" alt="">
</p>

OpenAnubis is the recovered, Yarn-mapped source of the 1.0 release for **Minecraft 1.21.11**. It is a normal Gradle project: open it in IntelliJ IDEA, edit it, build it.

## Build

Requires **JDK 21**.

```bash
./gradlew clean build   # build
./gradlew runClient     # run in development
```

On Windows, run `.\gradlew.bat` with the same tasks. The jar is written to `build/libs/`.

## Install

1. Install **Fabric Loader 0.20.1+** for Minecraft 1.21.11.
2. Put **Fabric API 0.141.6+1.21.11** and the built jar in the instance's `mods/` folder.
3. Launch the Fabric profile.

## Click GUI

Press **Right Shift** in a world or on the title screen. Rebind it in **Options → Controls → Key Binds**.

## Notes

- **137 built-in modules.** Litematica and Malilib are compile-only (EasyPlace); install Litematica to use those features.
- Local builds are unsigned, so the release check reports `NOT_CHECKED`; the original signed jar is untouched.
- Cheat client: using it on a server can get your account banned. Not affiliated with Mojang or Microsoft, provided as-is, and licensed **GPL-3.0-only**. Original client and design by 4ldenz.
