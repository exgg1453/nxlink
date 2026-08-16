# NX Link

Client-side Fabric mod for Minecraft 1.21 that mirrors another player on multiplayer servers.

## Commands

- `/link <player>` link to a player
- `/link off` stop mirroring
- `/link status` show current target and toggles
- `/link toggle <actions|items|chat|movement|look>`
- `/link swing <auto|attack|use>`

## Mirrored behaviour

- sneak, sprint, jump
- left click (attack / block breaking)
- right click (item use, bow, food, shield, block placing)
- main hand item selection from hotbar, creative fallback
- chat messages, with cooldown and command filtering
- optional movement and look mirroring

## Build

GitHub Actions builds the jar on every push. Artifact name: `nxlink-mod`.
