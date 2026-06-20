# AGENTS.md — Minecraft rd-132211 → Sony Ericsson S500i port

## What this is
A J2ME (MIDP 2.0 / CLDC 1.1) port of Minecraft **rd-132211** (RubyDung). The
original is a **desktop LWJGL/OpenGL** Java SE 6 program; this rewrites it for
Sony Ericsson **JP-7** phones (S500i) using the **Mascot Capsule Micro3D V3**
3D API (`com.mascotcapsule.micro3d.v3`).

## Source of truth
- Original decompiled reference (not in repo) lived under the conversation
  workspace `decompiled/com/mojang/rubydung/`. Logic was ported from there.
- API facts came from the official **Mascot Capsule v3 SDK** (javadoc +
  `MIDPSample10` which uses `renderPrimitives`). Key signature:
  `renderPrimitives(Texture, int x, int y, FigureLayout, Effect3D, int command,
  int numPrimitives, int[] vtx, int[] nrm, int[] texCoord, int[] colors)`.

## Hard rules
- **`stubs/` (Mascot Capsule) MUST NOT be packaged into the JAR.** The phone
  provides those classes natively; shipping the empty stubs breaks 3D. The
  build compiles stubs to a separate dir used only on the compile classpath.
- Target **Java 1.3 bytecode** (JDK 8 `-source/-target 1.3`), then **preverify**
  with ProGuard `-microedition` (adds CLDC StackMap attributes).
- CLDC has **no** `ArrayList`/generics, **no** `Math.random()`, **no** file I/O.
  Use `Vector`, `java.util.Random`, and RMS `RecordStore`. CLDC 1.1 **does**
  have `Math.sin/cos/sqrt` and `float`.

## Build
`./build.sh` (needs JDK8 at `/opt/jdk8u402-b06` or `$JAVA8_HOME`, and `proguard`).
Output: `dist/rd132211.jar` + `dist/rd132211.jad`.

## Map of the code
- `RubyDungMIDlet` — MIDlet entry.
- `GameCanvas` — MIDP Canvas, game loop, keypad input (replaces LWJGL loop).
- `WorldRenderer` — Mascot Capsule renderer; emits exposed block faces as
  textured quads in <256-primitive batches (replaces LevelRenderer/Tesselator/Chunk).
- `RayCast` — DDA voxel pick (replaces GL selection buffer).
- `Level`, `Player`, `AABB`, `Timer`, `Tile` — ported game logic.

## Ideas if continuing
- Fog (PATTR / distance) and the targeted-block highlight (renderHit is a stub).
- Chunk caching of quad batches to cut per-frame rebuild cost.
- Tune RADIUS/BATCH and perspective angle on real hardware.
