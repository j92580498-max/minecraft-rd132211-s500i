# Minecraft rd-132211 for Sony Ericsson S500i

A **Java ME / MIDP 2.0** port of the earliest public Minecraft prototype — **rd-132211** (codename *RubyDung*, 13 May 2009) — targeting the **Sony Ericsson S500i** and other phones on Sony Ericsson's **JP-7** platform.

The original `rd-132211.jar` is a **desktop** Java program built on **LWJGL + OpenGL** and compiled for Java SE 6. It cannot run on a feature phone as-is. This project reimplements the same game logic on top of **MIDP 2.0 / CLDC 1.1** and replaces the OpenGL renderer with one built on the phone's hardware-accelerated **Mascot Capsule Micro3D V3** API (`com.mascotcapsule.micro3d.v3`), which the JP-7 platform supports natively.

## Why Mascot Capsule

The S500i / JP-7 has no OpenGL ES, but it ships two 3D options in firmware:

- **Mascot Capsule Micro3D V3** (HI Corporation) — the native, fast software 3D engine
- **JSR-184 (M3G)** — the standard Mobile 3D Graphics API

This port uses **Mascot Capsule** because its immediate-mode `Graphics3D.renderPrimitives()` call maps cleanly onto RubyDung's "emit a batch of textured quads per frame" rendering style, and it is the faster path on JP-7 hardware.

## How the rendering works

Each frame the renderer:

1. Builds a camera (view) transform from the player's interpolated position and yaw/pitch via `AffineTrans.lookAt()`.
2. Walks the blocks in a radius around the player and emits the **exposed faces only** (same neighbour-culling as the original `Tile.render`).
3. Submits those faces as **textured quads** (`PRIMITVE_QUADS | PDATA_TEXURE_COORD | PDATA_COLOR_PER_FACE`) to `Graphics3D.renderPrimitives()`, in batches that respect the engine's limit of < 256 primitives per call.
4. Per-face brightness from the original (1.0 / 0.8 / 0.6 for top/sides/etc.) is folded into the per-face colour.

The terrain atlas (`terrain.png`) is converted to an 8-bit uncompressed BMP (`terrain.bmp`), the texture format Mascot Capsule expects.

## What carried over from the original

Ported almost verbatim (adapted to CLDC: `Vector` instead of `ArrayList`, `java.util.Random` instead of `Math.random`, RMS instead of file I/O):

- `Level` — world storage, lighting columns, save/load (now to RMS `RecordStore`)
- `Player` — movement, gravity, AABB collision response
- `AABB` — swept-axis collision clipping
- `Timer` — fixed 60 Hz tick accumulator
- `Tile` — block face/texture definitions

Reimplemented for the phone:

- `WorldRenderer` — Mascot Capsule renderer (replaces LWJGL `LevelRenderer` + `Tesselator` + `Chunk` display lists)
- `RayCast` — DDA voxel ray for block targeting (replaces the OpenGL selection-buffer picking, which has no Mascot equivalent)
- `GameCanvas` — MIDP `Canvas` game loop + keypad input (replaces the LWJGL `Display`/`Keyboard`/`Mouse` loop)
- `RubyDungMIDlet` — MIDlet lifecycle entry point

## Controls (numeric keypad)

| Key | Action |
|-----|--------|
| `2` / `8` | move forward / back |
| `4` / `6` | strafe left / right |
| `1` / `3` | turn left / right |
| `7` / `9` | look up / down |
| `5` | jump |
| `*` | break targeted block |
| `#` | place block |
| `0` | save world |

The D-pad also works (up/down to move, left/right to turn, fire to break).

## Project layout

```
src/      game source (the actual MIDlet — this is what ships)
stubs/    compile-time stubs for the Mascot Capsule API.
          These are provided NATIVELY by the phone and are NEVER packaged.
res/      terrain.bmp, icon.png, MANIFEST.MF
libs/     MIDP 2.0 + CLDC 1.1 API stubs (compile-only bootclasspath)
build.sh  build pipeline
dist/     output: rd132211.jar + rd132211.jad
```

## Building

Requires a **JDK 8** (to emit Java 1.3 bytecode) and **ProGuard** (for J2ME preverification — adds the CLDC `StackMap` attributes real devices require).

```bash
./build.sh
```

This produces `dist/rd132211.jar` and `dist/rd132211.jad`. Copy both to the phone (or load the `.jad` in an emulator such as KEmulator / J2ME Loader / a real JP-7 device) and install.

> The Mascot Capsule stub classes in `stubs/` are used **only** to compile against the API. They are deliberately excluded from the final JAR — the real implementation lives in the phone firmware, and shipping the empty stubs would break 3D rendering.

## Credits

- Original *RubyDung* / Minecraft rd-132211 by Markus "Notch" Persson / Mojang.
- Mascot Capsule Micro3D V3 by HI Corporation.
- This is a non-commercial preservation / homebrew port.
