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

In Creative, look for the **Pocket Boxes** tab with the Diamond Pocket Box icon. It holds all four boxes, both walls, and the three outlets.

## Step inside

Right-click a box to enter. Leave two air blocks above a solid floor so you have somewhere to stand next time. The glowing **Hard Pocket Box Walls** around the room are unbreakable in survival. Crafted **Pocket Box Walls** are breakable and give off no light. Matching walls join into a single panel with trim along the edges.

<p align="center">
  <img src="docs/connected-walls.png" width="616" alt="Hard Pocket Box Walls on the left and Pocket Box Walls on the right, each shown alone and as a four-by-four panel">
</p>

Right-click a hard wall with an empty main hand to leave, or use `/pocketboxes exit`. You return to the exact spot where you clicked the box, facing the same way. Each visitor keeps their own spot, even if they disconnect inside or someone moves the box.

If the spot is blocked, the box looks for a clear space nearby, then falls back to world spawn. Leaving the room another way, such as by teleporting out, clears your saved spot.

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
