# Void Abilities (Fabric, Java, Minecraft 1.21.4)

A new, separate mod (not part of World Flip / Storm Dragon). Everything runs through one item, the **Void Scepter** (Tools tab, or `/give @s voidabilities:void_scepter`).

- **Right-click**: use the selected ability
- **Sneak + right-click**: cycle to the next ability

| Ability | What it does |
|---|---|
| Black Hole Creation [NULL] | Spawns a growing void sphere where you aim. Pulls in entities, kills what reaches the core, erases blocks inside it (not bedrock). Never pulls or hurts the caster. Lasts 12 s. |
| Transmutation: Flesh | Turns inorganic blocks around the target into flesh-like blocks (nether wart, shroomlight, moss) |
| Transmutation: Copy | Duplicates the targeted block onto the face you are looking at |
| Transmutation: Repair | Repairs held tools, and cracked/damaged blocks near the target |
| Transmutation: Dismantle | Breaks inorganic blocks in a 3x3x3 area and drops the items |
| Transmutation: Rotate | Rotates blocks in a 3x3x3 area 90 degrees |
| Eldritch Metamorphosis | Regeneration and absorption, 30 s of wings (flight), and for 60 s a fatal hit heals you to half health instead of killing you |
| Possession & Callback Ping | Aim at a mob to possess it (aim again to release). Aim at nothing to ping: they run to you or attack what you aim at. A possessed mob that dies rises as a possessed zombie. Max 8. |
| Holographic Projection | Client-side fake terrain (lava moat, pit, pond, magma) around the target, visible to nearby players, real blocks restored after 15 s |

## Build

Needs JDK 21 and Gradle (or drop `src/` into the official Fabric example mod).

```
gradle wrapper
./gradlew build          # jar lands in build/libs/
./gradlew runClient      # test in a dev client
```

Versions are in `gradle.properties`. For a different Minecraft version, pick the matching yarn mappings, loader and Fabric API from https://fabricmc.net/develop and fix any renamed methods.

## Not done yet (scaffold limits)

- Drone possession: vanilla has no drones, so possession works on any mob. Swap in your own drone entity class when it exists.
- Tail growth and camera-appendage visuals need custom models/renderers; only wings (as flight) exist.
- Selected ability and the possessed list reset on server restart.
- Not compiled or run yet. Expect a few small mapping fixes on first build.
