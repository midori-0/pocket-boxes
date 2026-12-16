# Building and testing Pocket Boxes

Use a Java 21 JDK and set `JAVA_HOME` to that JDK. Run `./gradlew clean build` to create the two installable jars in `fabric/build/libs` and `neoforge/build/libs`.

## Dedicated server tests

The optional smoke profile uses disposable worlds. It places and removes blocks near spawn. Never point it at a world you play in.

1. Prepare a fresh `run` directory under each loader module. Follow the [Minecraft EULA](https://www.minecraft.net/eula) instructions for a local server.
2. Set `level-name=pocketboxes-smoke`, `server-ip=127.0.0.1` and `level-type=minecraft:flat` in each `run/server.properties`. Use different ports when running the servers together.
3. Run `./gradlew -Psmoke --parallel :fabric:runServer :neoforge:runServer`. Check both logs for `POCKET BOXES PASS`. Successful tests shut the servers down.
4. Repeat the command with the same worlds. Each log should also show `POCKET BOXES RELOAD PASS`. This checks the saved room address and outlet setting. The test then mines the original box and restores it at a new position.

The fixture checks the nine creative tab entries, return point persistence and cleanup, wall connections on all six faces, eight recipes, four room shells, hopper output, a partially filled destination, a save, fluid and energy insertion, and server tick progress during a 600 ms pocket block entity tick. It uses the loader's actual transfer interfaces. Build without `-Psmoke` for normal play.

## Client tests

Run `./gradlew -Psmoke :fabric:runClient :neoforge:runClient` on a desktop. Each client loads the block atlas, checks the texture coordinates emitted for a surrounded wall on both wall models, prints `POCKET BOXES CLIENT PASS`, and closes. Omit `-Psmoke` to play.

## Player checks

- Enter two boxes of the same tier and place different blocks in each. Move one box and confirm both rooms keep their contents.
- Mount an outlet on the floor, ceiling, and each wall. Cycle all six output faces and verify that only the adjacent receiver on the selected face gets resources.
- Enter from an off-center position, reconnect while inside, then leave with an empty hand. Check coordinates and rotation. Repeat with `/pocketboxes exit` and after another player moves the box.
- Teleport out to the Overworld. Check that `/data get entity @s "pocketboxes:return"` finds no entry. Repeat with a teleport past the room walls in the same dimension. Block a saved spot and check that the visitor can still leave.
- Check the Pocket Boxes tab and Functional Blocks on both clients. Build panels of both walls, add and remove blocks, and check the trim at the corners and across chunk boundaries.
