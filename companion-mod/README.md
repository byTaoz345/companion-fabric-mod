# Companion — Fabric client mod for Minecraft 26.1.2

A strictly client-side flying companion. It does not register a Minecraft entity, create anything on the integrated/dedicated server, or send custom packets. The model is submitted to the client world renderer through Fabric's `LevelRenderEvents.COLLECT_SUBMITS` event.

## Build it in your browser (no local Java, Gradle or IDE required)

This repository contains a GitHub Actions workflow at `.github/workflows/build.yml`. GitHub's runner installs JDK 25 and Gradle 9.5.1 and builds the mod automatically.

1. Open [GitHub](https://github.com/) and sign in.
2. Create a **new empty repository**. A name such as `companion-fabric-mod` is fine. Do not add a README, `.gitignore` or license during repository creation because these files are already in this project.
3. Open the new repository and choose **Add file → Upload files**.
4. Extract this project ZIP on your computer, open the extracted `companion-mod` folder, select all its contents (including the hidden `.github` folder), and drop them into GitHub's upload page. Make sure `.github/workflows/build.yml` is included.
5. Commit the uploaded files to the `main` branch.
6. Open the repository's **Actions** tab. Select **Build Companion Mod** and open the newest run. Wait until the workflow has a green check mark.
7. At the bottom of the successful run, open **Artifacts** and download `companion-minecraft-26.1.2`.
8. Extract the downloaded artifact ZIP. The mod file inside is `companion-1.0.0.jar`.

If the run fails, open the failed run and expand the **Build mod** step. The Gradle compiler output will show the exact source/API error; no local build tools are needed to view it.

## Requirements for playing

- Minecraft Java Edition **26.1.2**
- Fabric Loader **0.20.1**
- Fabric API **0.155.4+26.1.2**
- Java **25** in the Minecraft launcher/profile

Copy `companion-1.0.0.jar` into the `mods` folder of the Fabric 26.1.2 client profile. Fabric API must also be installed. The mod metadata declares `environment: client`; do not install it on a dedicated server.

## Local build (optional)

If you already have JDK 25 and Gradle 9.5.1 installed, run this in the project directory:

```bash
gradle --no-daemon clean build
```

The mod jar is created in `build/libs/companion-1.0.0.jar`.

## Project layout

```text
companion/
├── .github/workflows/build.yml
├── build.gradle
├── settings.gradle
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
├── src/
│   ├── client/java/dev/companion/
│   │   ├── CompanionClient.java
│   │   ├── command/CompanionCommands.java
│   │   ├── config/CompanionConfig.java
│   │   ├── dialog/DialogueManager.java
│   │   ├── render/CompanionFlightController.java
│   │   ├── render/CompanionModel.java
│   │   ├── render/CompanionRenderer.java
│   │   └── tracking/
│   │       ├── PlayerContextTracker.java
│   │       └── SessionStats.java
│   └── main/resources/
│       ├── fabric.mod.json
│       ├── default_config.json
│       ├── default_phrases.json
│       └── assets/companion/textures/entity/companion.png
└── LICENSE
```

## Commands

- `/companion toggle` — enable/disable companion, context tracking and dialogue.
- `/companion say` — force a random phrase for testing.
- `/paimon toggle` and `/paimon say` — command aliases.

## Config and phrases

On first launch the mod creates:

- `.minecraft/config/companion/config.json`
- `.minecraft/config/companion/phrases.json`

`periodicIntervalSeconds` is clamped to 180–300 seconds. `reactiveCooldownSeconds` is clamped to 5–60 seconds. Phrase categories are arrays of strings. Supported placeholders include `{minutes}`, `{deaths}`, `{diamonds}`, `{ancient_debris}`, `{players}`, `{ping}`, `{server}`, `{dimension}`, `{hp}`, `{hunger}`, `{death_x}`, `{death_y}`, `{death_z}` and `{attacker}`. Restart the client after manually editing JSON files.

Replace the texture at:

`src/main/resources/assets/companion/textures/entity/companion.png`

The model is assembled from vanilla `ModelPart` cubes in `CompanionModel.java`; its geometry can be changed without registering a custom entity.

## Tracking limitations

The tracker only records data observable by the local client during the current Minecraft process. Ore counts use the local block-break callback and count ore blocks broken by the local player (not ore items received from other sources). Damage attribution uses the last damage source exposed to the client. Tab-list player count and latency are sampled from the currently received player-info data. No hidden server data is queried. Session statistics are held in memory and reset when Minecraft is restarted.

## Version notes

Minecraft 26.1.2 uses Java 25. The source set is split into `src/client/java`, Fabric Loom's non-obfuscated plugin ID (`net.fabricmc.fabric-loom`) is used, and the Fabric Maven repository is configured for dependencies.
