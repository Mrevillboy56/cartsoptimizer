# Cart Optimizer 10x Improvement Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make CartsOptimizer feel like a real cart-PvP optimizer by removing the client-side dead-cart wait, improving placement correctness, preventing render crashes, and using the supplied TNT minecart artwork as the mod icon without adding a cluttered combat editor.

**Architecture:** Keep the mod client-only and interaction-focused. The mixin owns TNT-cart lifecycle prediction; the placement renderer owns only rail/cart validity feedback; settings remain a small properties file. No auto-aim, auto-click, packet spoofing, inventory automation, or large HUD is added.

**Tech Stack:** Java 21, Fabric Loader/API, Minecraft 1.21.11 official mappings, Fabric Loom, Mod Menu, PowerShell/System.Drawing for deterministic icon resizing.

**Spec:** This plan implements the cart-PvP optimization request and the supplied image at `C:\Users\nasri\Videos\Downloads\Pixel TNT Minecart on Rails (1).png`.

## Global Constraints

- Support Minecraft Java `1.21.11` and Java `21+`.
- Preserve the client-only `environment` and never send extra packets or change server entities.
- Keep the feature set focused on timing and placement; do not add a large visual HUD/editor.
- Keep Modrinth-facing descriptions honest about client-side combat-helper behavior and server permission requirements.
- Do not include generated `run/`, `build/`, logs, or worlds in the published source tree.

## Review Focus

- A primed cart must disappear locally only at the calculated safe cleanup point; regression check: build and inspect the mixin threshold path.
- Minecraft 1.21.11 line rendering must populate `LineWidth`; regression check: compile plus reproduce the preview path without the prior crash signature.
- Invalid configuration values must normalize to supported values; regression check: inspect `CartSettings.load()` and compile.
- A remote multiplayer server must not receive new packets from the mod; regression check: source scan for networking/packet sends.
- The published icon must be the supplied TNT minecart image at a practical Mod Menu size; regression check: inspect the final PNG dimensions and render it.

### Task 1: Finish the core optimizer baseline

**Files:**
- Modify: `src/client/java/com/cartsoptimizer/mixin/MinecartTNTMixin.java`
- Modify: `src/client/java/com/cartsoptimizer/ModState.java`
- Modify: `src/client/java/com/cartsoptimizer/config/CartSettings.java`

- [ ] Confirm the current cleanup threshold is frozen per cart and bounded by the cart's fuse.
- [ ] Keep the existing behavior unless a deterministic code-level defect is found; avoid speculative automation.
- [ ] Normalize `earlyTicksCap` to the documented `0..10` range and normalize hitbox cycling to `32/64/96/128`.
- [ ] Run the full Gradle build.

### Task 2: Make placement feedback reliable without a HUD editor

**Files:**
- Modify: `src/client/java/com/cartsoptimizer/render/PlacementPreview.java`

- [ ] Keep the existing rail/cart ghost as the single placement aid.
- [ ] Match the preview collision check to the minecart-sized placement volume and preserve slope height handling.
- [ ] Ensure the 1.21.11 line consumer receives an explicit line width before shape vertices are emitted.
- [ ] Run the full Gradle build and inspect the crash report path for the removed `Missing elements in vertex: LineWidth` failure.

### Task 3: Replace the icon with the supplied artwork

**Files:**
- Replace: `src/main/resources/assets/cartsoptimizer/icon.png`

- [ ] Resize the supplied square PNG to `128x128` without changing its subject or colors.
- [ ] Verify the output has a valid PNG signature and is the TNT minecart artwork supplied by the user.
- [ ] Run the build so the icon is included in the remapped jar.

### Task 4: Document the product honestly

**Files:**
- Modify: `README.md`

- [ ] Describe the real felt benefit: faster reuse of an exploded rail on latency, correct placement preview, and fuse timing.
- [ ] Keep the no-auto-aim/no-auto-click/no-extra-packets boundary explicit.
- [ ] Keep Modrinth metadata and server-permission language accurate.

### Task 5: Publish and verify

**Files:**
- Publish all tracked source files except generated runtime/build artifacts.

- [ ] Run `./gradlew.bat build --no-daemon` with the local Java 25 runtime.
- [ ] Publish the verified tree to `Mrevillboy56/cartsoptimizer` on `main`.
- [ ] Re-fetch the GitHub tree and confirm the icon, README, source, and build files are present.

