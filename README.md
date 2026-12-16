<p align="center">
  <img src="docs/pocket-boxes.png" width="570" alt="Pocket Boxes">
</p>

Build a workshop inside a single block. Put a smelter in an Iron Pocket Box, run its output into an Item Outlet, and collect the ingots in a chest beside the box. Pick up the box and the whole workshop moves with it.

## Choose a room

| Pocket Box | Usable space | Crafting center |
| --- | --- | --- |
| Iron | 3 × 3 × 3 | Block of Iron |
| Gold | 6 × 6 × 6 | Block of Gold |
| Diamond | 12 × 12 × 12 | Block of Diamond |
| Netherite | 24 × 24 × 24 | Block of Netherite |

Surround an iron ingot with eight cobblestone blocks to make **eight Pocket Box Walls**. Mix and match any stones in the `#c:cobblestones` item tag, including cobblestone and cobbled deepslate. Surround the material block for your tier with those eight walls to craft a box.

Place the box and right-click it to step inside. The glowing **Hard Pocket Box Walls** around the room are unbreakable in survival. The walls you craft are ordinary building blocks and give off no light.

Right-click a hard wall with an empty main hand to leave. If every wall is covered, use `/pocketboxes exit`. Leave two air blocks above a solid floor somewhere inside so you can get back in. If someone picks up the box while you're inside, the exit takes you to world spawn until the box is placed again.

## Send resources outside

Place an outlet against a hard wall, floor, or ceiling. Feed it from inside the room. Right-click to cycle the **outside face** through north, east, south, west, up, and down. New outlets start on north. Sneak while placing a pipe or hopper against an outlet.

| Outlet | Center ingredient | Connect outside | Buffer |
| --- | --- | --- | --- |
| Item | Hopper | Chest or item input | One stack |
| Fluid | Bucket | Tank or fluid input | Eight buckets |
| Energy | Block of Redstone | Battery or power input | 64,000 FE or E |

For each outlet, put the center ingredient between two Pocket Box Walls. Place an iron ingot directly above it and another below it. Leave the corners empty.

The outlet pushes into the block touching the selected face. If the receiver is full or missing, the outlet keeps the remainder and retries. For example, set an Item Outlet to **Down** and put a chest directly under the Pocket Box.

## Installation

Use **Minecraft Java Edition 1.21.1** with Java 21. Install the matching Pocket Boxes jar on the client and the server.

- **Fabric** requires Fabric Loader 0.16.14 or later and Fabric API for 1.21.1. Team Reborn Energy is included.
- **NeoForge** requires 21.1.172 or later in the 21.1 series.

## How rooms run

An opened room stays active while its exterior box is ticking or a player is inside. All rooms share one dimension with its own simulation thread. A slow machine can slow other rooms without forcing the Overworld to wait for each pocket tick.

Threaded simulation is experimental. The worlds still share server resources, and saving, connecting players, and moving between dimensions require coordination. Mods that assume every world runs on the server thread may be incompatible. Back up an existing world before adding Pocket Boxes and avoid combining it with other dimension threading mods.
