# CartsOptimizer

A client-side quality-of-life mod for TNT-minecart fights, for Minecraft Java 1.21.11 on Fabric.

## The problem

When a TNT minecart explodes, the dead cart stays on *your* screen until the server tells your game it's gone. In that gap you click the rail to place the next cart — but the dead cart is still there, so your click does nothing and you lose the moment. And in PvP it's hard to see where enemy carts are or exactly when one will blow.

## What it does

- **Dead-cart cleanup** — removes your client copy of the cart the instant its fuse ends, so the rail is clickable again right away and you place your next cart without waiting.
- **Rail placement ghost** — aim at a rail while holding a minecart/TNT minecart and a box appears exactly where the cart will spawn (**yellow** = TNT minecart, **green** = plain minecart, **red** = spot already blocked).
- **Minecart hitbox outlines** — nearby placed minecarts (yours *and other players'*) get an outline so you can see them clearly in PvP. **TNT carts bright red**, other carts gray. Configurable range.
- **Fuse countdown** — exact time until explosion (`TNT x.xs`) to the nearest primed cart, colored amber → red as it runs out.

Everything is client-side: it never changes server-side entities, reach, or actual hitboxes, and never sends extra packets. Server rules still take priority. Do not use the cleanup or outline features on multiplayer servers where client-side combat helpers are not allowed.

## What you should feel in a real test

The main optimization is the dead-cart wait, so it is easiest to notice on a remote server or a test server with real latency. In an integrated singleplayer world the client and server run together, so vanilla already removes the cart almost immediately and the difference can be nearly invisible. Test by priming a TNT cart, waiting for the explosion, and placing the next cart on the same rail; with latency, the local dead-cart copy is cleared before the server's removal packet arrives.

The placement outline is deliberately in-world rather than a dashboard: hold a minecart, aim at a rail, and the outline shows the exact cart-sized spawn space. Green means the cart can fit, yellow means TNT minecart, and red means another cart is occupying the space.

## Config (Mod Menu)

If you have Mod Menu installed, CartsOptimizer shows up there with a config screen. Every setting is saved the instant you tap it:

- **Dead-cart cleanup** on / off
- **Early clear** — how many ticks early to clear (0–10, default 5)
- **Rail placement box** on / off
- **Fuse countdown** on / off
- **Minecart hitbox outlines** on / off
- **Hitbox range** — 32 / 64 / 96 / 128 blocks (default 64)
- **Done** closes the screen

## Default keys

| Key | Action |
| --- | --- |
| `F9` | Toggle dead-cart cleanup |
| `F8` | Toggle debug line |
| `F7` | Toggle rail placement box |
| `F6` | Toggle minecart hitbox outlines |

All rebindable in Options → Controls.

## Commands

All client-side, nothing sent to the server.

- `/cartsopt` — toggle the mod
- `/cartsopt on` / `/cartsopt off`
- `/cartsopt preview` — toggle the rail placement box
- `/cartsopt hud` — toggle the fuse countdown
- `/cartsopt hitbox` — toggle minecart hitbox outlines
- `/cartsopt range` — cycle hitbox range (32 → 64 → 96 → 128)
- `/cartsopt debug` — toggle the debug line

## Config file

Settings also live in `config/cartsoptimizer.properties`:

- `explodeCleanup` — clear the dead cart at the end of the fuse (default `true`)
- `earlyTicksCap` — maximum ticks to clear before the bang, one tick is 50ms (default `5`)
- `placementPreview` — rail placement box (default `true`)
- `fuseHud` — fuse countdown (default `true`)
- `hitbox` — minecart hitbox outlines (default `true`)
- `hitboxRange` — hitbox range in blocks; supported values are `32`, `64`, `96`, and `128` (default `64`)
- `debug` — status line (default `false`)

## Modrinth publishing notes

This project is a Fabric client mod and is distributed under the MIT license. The project description must accurately disclose the client-only cleanup, placement preview, fuse HUD, and entity outlines. The outline and cleanup features can affect competitive play, so they should only be enabled where the server owner permits them. Do not describe this project as an approved cheat, hack, or bypass.

## How it works

One mixin on `MinecartTNT.tick`. Once a cart has been seen primed, the mod freezes how many ticks early to drop it — decided exactly once from your ping at that moment, so timing is consistent instead of flickering. The client fuse counts down on your machine too, and when it reaches the frozen threshold the mod calls `discard()` on your local copy. Nothing about this reaches the server. For the full write-up, including why the rail is safe, see `MinecartTNTMixin`.

## Source

https://github.com/Mrevillboy56/cartsoptimizer

## Requirements

- Minecraft Java 1.21.11
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 21 or newer
- Mod Menu (optional, for the in-game config screen)

## License

MIT. See `LICENSE`.
