# Paimon Companion — Fabric client mod for Minecraft 26.1.2

A client-side Paimon companion using the supplied Mimodel hierarchy and textures. The rig is imported as nested vanilla model parts and receives procedural flight, head-tracking, hair, cape, scarf, arm and action animations. The mod also includes a spring-smoothed world-space flight controller, local interaction hit volume, retro note-block voice chirps and contextual dialogue.

## Requirements

- Minecraft Java Edition **26.1.2**
- Fabric Loader **0.19.3**
- Fabric API **0.155.2+26.1.2**
- Java **25**

Install the JAR in the client's `mods` folder together with Fabric API. This mod is client-only.

## Commands

- `/paimon` or `/paimon menu` — show the interaction command menu.
- `/paimon toggle` — enable or disable Paimon.
- `/paimon say` — play a random dialogue line.
- `/paimon pet` — pet her.
- `/paimon boop` — give her a gentle nose boop.
- `/paimon hug` — hug.
- `/paimon wave` — wave.
- `/paimon dance` — dance.
- `/paimon spin` — spin.
- The old `/companion` command root remains as a backward-compatible alias.

## Interactions and behavior

Look at Paimon and left-click to bonk her; she reacts with an annoyed line and a short hurt animation. Right-click her to pet her; she responds happily. The local hit volume checks for a closer block hit so interactions do not pass through walls. Opening and closing interfaces can trigger short retro sound cues and dialogue.

Paimon also acts on her own: after a randomized interval she may wave, dance, spin or complain that she is bored. Context tracking reacts to sprinting, swimming, jumping, crouching, using an item, elytra flight, damage, low health, hunger, mining progress, valuable ore, weather, night and dimension changes. Phrases are stored in `.minecraft/config/companion/phrases.json`. New bundled phrases are merged into an existing file without deleting your edited lines or custom categories.

## Multiplayer limitation

Paimon is a local client-side companion, not a server-registered Minecraft entity. This is intentional: registering a custom entity type on the server would require the mod on the server and would prevent joining ordinary unmodded servers. Your client can see, pet and bonk Paimon in singleplayer and while connected to a server; other players do not see her, and server-side players cannot interact with her.

## Model and rendering

The supplied `PAIMON.mimodel` rig is converted to a runtime model hierarchy. Original textures are packed into one atlas while their UV coordinates are preserved. Flight placement is calculated in world space rather than from camera yaw. Her body turns toward its travel direction and her head independently tracks the player. A damped spring smooths target changes to prevent abrupt movement.

## Build

The GitHub Actions workflow builds with Java 25 and Gradle 9.9.3. Open **Actions**, select the latest successful build run, and download the `companion-minecraft-26.1.2` artifact.
