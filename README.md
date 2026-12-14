# X-Bow PvP

X-Bow PvP is a lightweight Fabric client mod for TNT minecart fights. It keeps the important information in the world where you need it: minecart hitboxes, placement previews, fuse timing, and dropped carts.

The internal mod ID remains `cartsoptimizer` for compatibility with existing installs and configuration files.

A client side quality-of-life mod for TNT minecart fights, for Minecraft Java 1.21.11 on Fabric. Silicon is an optional companion that can manage CartsOptimizer updates in its own update screen.

## The problem

When you shoot a TNT minecart with an arrow that is not burning, the cart does not blow up. The game destroys it and drops a minecart item on the ground. On your screen the cart model goes away in the same instant, so it looks like the cart just vanished, and you cannot tell that a cold arrow was the cause. In a tight fight that lost second costs you the next placement.

Separately, when a TNT minecart does explode, the dead cart model stays on your screen until the server's remove packet arrives. In that gap you click the rail to place the next cart, the dead cart is still there, your click hits it, and the rail does not go down.

This mod does not try to remove the gap with magic. It shows you what is actually happening, and it lets you clear the dead cart on your own screen so your clicks reach the rail.

## What actually happens to a cart, from the game code

These are read from the real `MinecartTNT` class, not guessed:

- A TNT minecart only explodes when the thing that hits it is an arrow with fire on it. A cold arrow, a melee hit, or a fall all run the normal damage path instead.
- When the cart is destroyed by a source that does not light it, and it is nearly standing still, the game drops a `TNT_MINECART` item. That dropped item is the minecart you saw disappear.
- Damage from fire blocks and explosions also lights the cart.
- The server tells your game to remove an entity, but that packet carries no reason. So a client cannot know from the packet alone if the cart blew up or was killed some other way. The mod works that out from what it can see, which is why it is best effort and not a promise.

## What the mod draws and does

- **Minecart box.** A box around every cart within the selected range, drawn at the entity's real bounding box (0.98 wide, 0.7 tall). It is depth tested, so a cart behind a wall is hidden. A primed cart turns orange, then red as the fuse gets low. If the box and the drawn cart are slightly apart while the cart moves, that is correct: the box is where the game says the hitbox is, and the model is smoothed between ticks.
- **Dropped cart box.** A bright cyan box on any dropped `TNT_MINECART` item within 16 blocks, so a cart that broke shows up as a cart on the floor instead of nothing.
- **Placement box.** Aim at a rail or a block while holding a minecart and a ghost cart appears where it would land, with the same size and rail height the game uses. Yellow means a TNT minecart, green means a plain one, red means the spot is blocked, on fire, or has no floor to hold a rail.
- **Fuse countdown.** Optional. When enabled, a small readout shows the closest primed cart in seconds.
- **Dead-cart cleanup.** On by default. Your client stops drawing a primed cart a few ticks before it blows, so the rail is clickable again right away. The server still explodes and removes the real cart exactly as before.
- **Fast cart placement.** On by default. After vanilla accepts a minecart placement, the local four-tick right-click wait is cleared so the next attempt is ready immediately. The mod does not click, edit inventory, or bypass server validation.

There are no key binds, sounds, screen flashes, auto-clicking, inventory edits, or particle changes. The only input is an optional command.

## What it never does

Everything here runs on your own client. It does not move carts, change reach, change hitboxes, or send extra packets. It does not aim for you. The boxes are drawn on your screen only.

## Trust and server behavior

CartsOptimizer has no hidden network connection, telemetry, auto-clicker, aim assist, reach change, inventory prediction, packet injection, or server-side component. Silicon is optional and is the separate update manager. The optimizer only changes the local presentation of carts and the local copy of an already-finished primed cart; the server remains authoritative.

## Commands

All client side. Nothing is sent to the server. Typing `/cartsopt` with no argument prints the current state.

- `/cartsopt cleanup` toggles dead-cart cleanup
- `/cartsopt fastplace` toggles the local minecart placement cooldown
- `/cartsopt preview` toggles the placement box
- `/cartsopt fuse` toggles the fuse countdown
- `/cartsopt hitbox` toggles the cart boxes
- `/cartsopt dropbox` toggles the dropped cart boxes

## Config (Mod Menu)

If Mod Menu is installed, CartsOptimizer has a config screen there. Every button saves the moment you press it. The same settings also live in `config/cartsoptimizer.properties`.

- `explodeCleanup` (default `true`) clear the dead cart near the end of the fuse, on your screen only
- `fastPlace` (default `true`) clear the local right-click cooldown after an accepted minecart placement
- `earlyTicksCap` (default `5`, range 0 to 10) how many ticks early to clear
- `placementPreview` (default `true`) placement box
- `fuseHud` (default `false`) fuse countdown
- `hitbox` (default `true`) cart boxes
- `hitboxRange` (default `64`) cart/drop box range; `/cartsopt range` cycles 32, 64, 96, 128
- `dropBox` (default `true`) dropped cart boxes

## How it works

When a TNT minecart becomes primed, CartsOptimizer tracks its local fuse and calculates a small latency-aware lead. Near the end of the fuse it removes only the client copy, so the stale cart no longer blocks your next placement while the server continues to process the real cart and explosion normally.

When vanilla accepts a minecart placement, the mod clears the local right-click cooldown so the next placement attempt is ready immediately. It does not click for you, edit your inventory, or send extra placement packets; every placement still goes through the normal server check.

The placement ghost and hitboxes are rendered from the client world. The ghost only appears on a valid rail under your crosshair, and the cart box uses the entity's real bounding box. The bright cyan box marks the cart currently under your crosshair. These visuals do not change collision or reach.

Everything is client-side. The server remains authoritative for cart state, explosions, inventory, collision, and accepted placements.

## How to test it

Use a test world or a server where client info mods are allowed.

1. **Cold arrow.** Put a TNT minecart on a rail and shoot it with an arrow that has no flame. It should not explode. The cart should disappear and a cyan box should identify the dropped minecart item.
2. **Flame arrow.** Shoot the same setup with a flame arrow. It should explode, no drop line, and the cart box should turn orange then red before the bang.
3. **Behind a wall.** Stand so a cart is behind a solid block. Its box must not draw through the wall.
4. **Rejected placement.** Try to place a cart where there is no rail and no floor under the spot, or where a cart already sits. The ghost should be red and the cart should not place.

## Requirements

- Minecraft Java 1.21.11
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 21 or newer
- Mod Menu (optional, for the config screen)
- Silicon (optional companion, for its shared update manager and mod hub)

## License

MIT. See `LICENSE`.
