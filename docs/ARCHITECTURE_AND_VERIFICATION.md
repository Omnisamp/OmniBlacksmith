# OmniBlacksmith - Architecture, Provenance, and Verification

## Development Provenance

Consolidates five RPG gear progression systems designed for our OmniSMP server since February-July 2026 (`OmniGemStone`, `OmniIdentify`, `OmniSet`, `OmniGemLevel`, `OmniForge`, `OmniSoulbind`) into one modular Paper/Folia plugin.

## Module Architecture

Independent toggleable modules under `com.salyvn.omniblacksmith.*`: `forge` (Star-Force odds & protection scrolls), `gem` (socketed gemstones & fusion), `identify` (unidentified item appraisal), `set` (PDC-backed 2pc/4pc armor set attribute modifiers), `soulbind` (owner binding), and `gui`.

## Concurrency, Folia Safety, and Persistence

Folia-supported (`folia-supported: true`), PersistentDataContainer (PDC) item serialization with strict shutdown guards (`isEnabled` check on attribute cleanup) and deterministic roll evaluation.

## Project Icon Asset

The project icon (`assets/icon_3d.png`) is a deterministic 3D orthographic isometric render created in Blender 5.0.1 (`BLENDER_EEVEE`, `Closest` nearest-neighbor pixel filtering) using standard Minecraft 1.21.4 block and extruded 3D item geometry. Zero generative AI image models were used.

## Automated Testing and Live Verification

Verified with JUnit 5 domain suites (`OmniBlacksmithTest`, `BlacksmithDomainEdgeTest`), `./gradlew test shadowJar`, strict bytecode audit (0 Folia/I/O errors), and full 08:10 live Paper 1.21.4 walkthrough.

- Public Source Repository: https://github.com/Omnisamp/OmniBlacksmith
- 3D Blender Icon Asset: https://github.com/Omnisamp/OmniBlacksmith/blob/main/assets/icon_3d.png
- Live Paper 1.21.4 Gameplay Walkthrough: https://omnisamp.github.io/omni-media/videos/omniblacksmith_showcase.mp4?v=4
