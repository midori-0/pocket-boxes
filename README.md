<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/pocket-boxes-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/pocket-boxes-light.png">
    <img src="docs/pocket-boxes-light.png" width="600" alt="Pocket Boxes">
  </picture>
</p>

Pocket Boxes is a Minecraft 1.21.1 mod for Fabric and NeoForge that puts portable interior rooms inside single blocks. Build contraptions inside a box, move the block without losing its contents, and push items, fluids, and energy out through its exterior faces.

## Requirements

Install the matching jar on both the client and the server.

| Loader | Requirements |
| --- | --- |
| **Minecraft** | Java Edition 1.21.1 (Java 21) |
| **Fabric** | Fabric Loader 0.16.14+, Fabric API for 1.21.1 (Team Reborn Energy 4.1.0 is bundled) |
| **NeoForge** | NeoForge 21.1.172+ (`[21.1.172, 21.2)`) |

## Pocket Boxes and Crafting

| Tier | Usable Interior | Center Block |
| --- | --- | --- |
| Iron Pocket Box | 3 × 3 × 3 | Block of Iron |
| Gold Pocket Box | 6 × 6 × 6 | Block of Gold |
| Diamond Pocket Box | 12 × 12 × 12 | Block of Diamond |
| Netherite Pocket Box | 24 × 24 × 24 | Block of Netherite |

Craft **Pocket Box Walls** first, then surround the tier's storage block with eight walls to make a box. Mining and relocating a Pocket Box preserves its bound room and contents. Pocket Boxes cannot be placed inside the pocket dimension.

```text
Pocket Box Wall (×8)       Pocket Box (×1)            Resource Outlet (×1)
[ C ] [ C ] [ C ]          [ W ] [ W ] [ W ]          [   ] [ I ] [   ]
[ C ] [ I ] [ C ]          [ W ] [ B ] [ W ]          [ W ] [ X ] [ W ]
[ C ] [ C ] [ C ]          [ W ] [ W ] [ W ]          [   ] [ I ] [   ]

C = #c:cobblestones (cobblestone, cobbled deepslate, etc.)
I = Iron Ingot   W = Pocket Box Wall   B = Tier Block   X = Outlet Center
```

In Creative mode, all four boxes, both wall types, and all three outlets appear under the **Pocket Boxes** tab (Diamond Pocket Box icon) as well as Functional Blocks.

## Walls and Navigation

Rooms are bounded by **Hard Pocket Box Walls**, which emit light and cannot be broken in survival (including by the Wither or Ender Dragon). Crafted **Pocket Box Walls** are breakable with a pickaxe and emit no light. Adjacent walls of the same type connect into continuous trimmed panels across block faces and chunk boundaries.

<p align="center">
  <img src="docs/connected-walls.png" width="616" alt="Hard Pocket Box Walls on the left and Pocket Box Walls on the right, shown individually and as 4x4 connected panels">
</p>

- **Enter**: Right-click a placed Pocket Box. Keep two blocks of air above a solid floor inside so visitors have space to stand.
- **Exit**: Right-click any Hard Pocket Box Wall with an empty main hand, or run `/pocketboxes exit`.
- **Return points**: Each player's entry coordinates and facing direction are stored individually and survive disconnects or moving the box. If the saved spot is obstructed, the mod searches nearby clear space before falling back to world spawn. Leaving the pocket dimension by another method (such as teleporting out) clears the saved return point.

## Resource Outlets

Place an outlet inside a room against a Hard Pocket Box Wall (wall, floor, or ceiling) and feed resources into it from the interior. Right-click an outlet to cycle which exterior face of the Pocket Box it outputs from (`north`, `east`, `south`, `west`, `up`, `down`; defaults to `north`). Sneak while placing pipes or hoppers directly against an outlet.

| Outlet | Center (`X`) | Exterior Target | Internal Buffer |
| --- | --- | --- | --- |
| Item Outlet | Hopper | Chest or item handler | 1 stack |
| Fluid Outlet | Bucket | Tank or fluid handler | 8 buckets |
| Energy Outlet | Block of Redstone | Battery or energy receiver | 64,000 FE (NeoForge) / E (Fabric) |

Outlets push into the adjacent block on the selected exterior face. If the destination is missing or full, the outlet retains the remainder and retries automatically.

## Threaded Simulation

All rooms live in a shared dimension (`pocketboxes:pockets`) ticked on a dedicated simulation thread. An opened room stays active while its exterior box is ticking or a player is inside. Heavy setups inside a pocket room can slow other pocket rooms without blocking Overworld ticks on every server tick.

**Experimental**: Pocket rooms still share JVM and server resources, and saves, player logins, and dimension transfers coordinate with the main server thread. Mods that assume every `ServerLevel` ticks on the main server thread may misbehave. Back up existing worlds before installing Pocket Boxes and do not combine it with other dimension-threading mods.

## Building and Testing

Requires a Java 21 JDK (`JAVA_HOME`).

```bash
./gradlew clean build
```

Installable jars are written to `fabric/build/libs/` and `neoforge/build/libs/`. See [docs/testing.md](docs/testing.md) for the optional `-Psmoke` server and client test suite.
