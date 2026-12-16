package dev.pocketboxes.test;

import com.mojang.authlib.GameProfile;
import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.block.BoxEntity;
import dev.pocketboxes.block.OutletEntity;
import dev.pocketboxes.block.Tier;
import dev.pocketboxes.client.WallConnections;
import dev.pocketboxes.sim.PocketWorker;
import dev.pocketboxes.world.ReturnPoint;
import dev.pocketboxes.world.Room;
import dev.pocketboxes.world.RoomDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Run with -Psmoke in a disposable flat world named pocketboxes-smoke. */
public final class SmokeTest {
    private final AtomicInteger progress = new AtomicInteger();
    private volatile int independentTicks;
    private BlockPos box;
    private int start;
    private boolean released;

    public void step(MinecraftServer server) {
        if (!server.getWorldPath(LevelResource.ROOT).normalize().endsWith("pocketboxes-smoke")) return;
        int tick = progress.incrementAndGet();
        ServerLevel level = server.overworld();
        if (tick == 10) {
            PocketWorker worker = PocketWorker.get(server);
            require(worker != null && !worker.isWorker(), "missing worker");
            box = level.getSharedSpawnPos().atY(100);
            start = tick;
            creativeTab(level);
            returnPoints(level, worker);
            recipes(level);
            verifyReload(level, worker);
            setup(level, worker);
        }
        if (box == null) return;
        require(tick - start < 500, "transfer timeout");
        Container chest = (Container) level.getBlockEntity(box.north());
        if (!released && chest.getItem(0).getCount() == 64) {
            require(chest.getItem(0).is(Items.DIAMOND), "wrong item");
            server.saveEverything(true, true, false);
            chest.setItem(1, ItemStack.EMPTY);
            released = true;
        }
        if (released && chest.getItem(1).getCount() == 9 && TestPorts.received(level, box)) {
            require(independentTicks >= 5, "main thread stalled with pocket thread");
            System.out.println("POCKET BOXES PASS: creative tab, return points, connected walls, recipes, four shells, hopper, partial insertion, save, fluid, energy, "
                    + independentTicks + " independent main ticks");
            server.halt(false);
        }
    }

    private static void creativeTab(ServerLevel level) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(PocketBoxes.id("main"));
        require(tab != null && tab.getIconItem().is(PocketBoxes.ITEMS.get("diamond_pocket_box")), "creative tab icon");
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess()));
        require(tab.getDisplayItems().size() == 9, "creative tab size");
        for (Item item : PocketBoxes.ITEMS.values()) {
            require(tab.getDisplayItems().stream().anyMatch(stack -> stack.is(item)), "missing tab entry " + item);
        }
    }

    private static void returnPoints(ServerLevel outside, PocketWorker worker) {
        ServerPlayer player = new ServerPlayer(outside.getServer(), outside,
                new GameProfile(UUID.randomUUID(), "BoxTest"), ClientInformation.createDefault());
        ReturnPoint.Access access = (ReturnPoint.Access) player;
        Room room = new Room(3, Tier.IRON);
        ReturnPoint point = new ReturnPoint(room.bounds(), outside.dimension(), new Vec3(0.21875, 71, -4.34375), 42, 15);
        player.setServerLevel(worker.level());
        access.pocketboxes$setReturnPoint(point);
        CompoundTag saved = new CompoundTag();
        player.addAdditionalSaveData(saved);
        player.setServerLevel(outside);
        require(access.pocketboxes$returnPoint() == null, "stale return point after changing dimensions");
        player.readAdditionalSaveData(saved);
        player.setServerLevel(worker.level());
        require(point.equals(access.pocketboxes$returnPoint()), "return point lost on reconnect");
        player.moveTo(room.origin().offset(2, 1, 2), 0, 0);
        require(point.room().isInside(player.blockPosition()), "invalid room bounds");
        require(!point.room().isInside(room.origin().east(10)), "room bounds extend past the shell");
        player.setServerLevel(outside);
    }

    private static void recipes(ServerLevel level) {
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            slots.add(new ItemStack(i % 2 == 0 ? Items.COBBLESTONE : Items.COBBLED_DEEPSLATE));
        }
        slots.set(4, new ItemStack(Items.IRON_INGOT));
        ItemStack walls = craft(level, slots);
        require(walls.is(PocketBoxes.ITEMS.get("pocket_box_wall")) && walls.getCount() == 8, "wall recipe");
        slots.replaceAll(stack -> walls.copyWithCount(1));
        Item[] materials = {Items.IRON_BLOCK, Items.GOLD_BLOCK, Items.DIAMOND_BLOCK, Items.NETHERITE_BLOCK};
        for (Tier tier : Tier.values()) {
            slots.set(4, new ItemStack(materials[tier.ordinal()]));
            require(craft(level, slots).is(PocketBoxes.ITEMS.get(tier.id() + "_pocket_box")), "box recipe");
        }
        for (int i : new int[]{0, 2, 6, 8}) slots.set(i, ItemStack.EMPTY);
        slots.set(1, new ItemStack(Items.IRON_INGOT));
        slots.set(7, new ItemStack(Items.IRON_INGOT));
        Item[] centers = {Items.HOPPER, Items.BUCKET, Items.REDSTONE_BLOCK};
        String[] outlets = {"item_outlet", "fluid_outlet", "energy_outlet"};
        for (int i = 0; i < centers.length; i++) {
            slots.set(4, new ItemStack(centers[i]));
            require(craft(level, slots).is(PocketBoxes.ITEMS.get(outlets[i])), "outlet recipe");
        }
    }

    private static ItemStack craft(ServerLevel level, List<ItemStack> slots) {
        CraftingInput input = CraftingInput.of(3, 3, slots);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow()
                .value().assemble(input, level.registryAccess());
    }

    private void verifyReload(ServerLevel outside, PocketWorker worker) {
        if (!(outside.getBlockEntity(box) instanceof BoxEntity previous)) return;
        int id = previous.room();
        RoomDirectory directory = RoomDirectory.get(outside.getServer());
        require(directory.exterior(id).pos().equals(box), "lost exterior address");
        Room old = new Room(id, previous.tier());
        worker.execute(() -> {
            BlockPos outlet = old.origin().offset(2, 1, 1);
            require(worker.level().getBlockEntity(outlet) instanceof OutletEntity restored
                    && restored.face() == Direction.EAST, "lost outlet after restart");
            System.out.println("POCKET BOXES RELOAD PASS");
        });
        Block block = previous.getBlockState().getBlock();
        ItemStack drop = Block.getDrops(previous.getBlockState(), outside, box, previous).getFirst();
        outside.removeBlock(box, false);
        BlockPos moved = box.west(4);
        place(outside, moved, block);
        require(BlockItem.updateCustomBlockEntityTag(outside, null, moved, drop), "missing drop data");
        require(((BoxEntity) outside.getBlockEntity(moved)).bind() == id, "lost room when moved");
        require(directory.exterior(id).pos().equals(moved), "stale exterior address");
        outside.removeBlock(moved, false);
    }

    private void setup(ServerLevel outside, PocketWorker worker) {
        for (Tier tier : Tier.values()) {
            BlockPos pos = box.offset(tier.ordinal() * 3, 0, 0);
            place(outside, pos, PocketBoxes.BLOCKS.get(tier.id() + "_pocket_box"));
            BoxEntity entity = (BoxEntity) outside.getBlockEntity(pos);
            Room room = new Room(entity.bind(), tier);
            worker.execute(() -> checkShell(worker.level(), room));
        }
        place(outside, box.north(), Blocks.CHEST);
        Container chest = (Container) outside.getBlockEntity(box.north());
        for (int i = 0; i < chest.getContainerSize(); ++i) {
            chest.setItem(i, new ItemStack(Items.DIAMOND, i == 0 ? 62 : 64));
        }
        place(outside, box.east(), PocketBoxes.BLOCKS.get("fluid_outlet"));
        place(outside, box.south(), PocketBoxes.BLOCKS.get("energy_outlet"));

        Room room = new Room(((BoxEntity) outside.getBlockEntity(box)).room(), Tier.IRON);
        worker.execute(() -> {
            require(worker.isWorker(), "wrong owner");
            ServerLevel inside = worker.level();
            BlockPos item = room.origin().offset(1, 1, 1);
            inside.addBlockEntityTicker(new TickingBlockEntity() {
                private boolean done;

                @Override
                public void tick() {
                    require(worker.isWorker(), "block entity tick ran on server thread");
                    int before = progress.get();
                    long until = System.nanoTime() + 600_000_000L;
                    while (System.nanoTime() < until) Thread.onSpinWait();
                    independentTicks = progress.get() - before;
                    done = true;
                }

                @Override public boolean isRemoved() { return done; }
                @Override public BlockPos getPos() { return item; }
                @Override public String getType() { return "pocketboxes:slow_test_machine"; }
            });
            place(inside, item, PocketBoxes.BLOCKS.get("item_outlet"));
            place(inside, item.above(), Blocks.HOPPER);
            ((Container) inside.getBlockEntity(item.above())).setItem(0, new ItemStack(Items.DIAMOND, 11));
            BlockPos fluid = item.east();
            BlockPos energy = fluid.east();
            place(inside, fluid, PocketBoxes.BLOCKS.get("fluid_outlet"));
            place(inside, energy, PocketBoxes.BLOCKS.get("energy_outlet"));
            ((OutletEntity) inside.getBlockEntity(fluid)).cycle();
            OutletEntity power = (OutletEntity) inside.getBlockEntity(energy);
            power.cycle();
            power.cycle();
            TestPorts.insert(inside, fluid, energy);
        });
    }

    private static void checkShell(ServerLevel level, Room room) {
        room.prepare(level);
        int end = room.tier().size + 1;
        BlockPos origin = room.origin();
        for (BlockPos p : BlockPos.betweenClosed(origin, origin.offset(end, end, end))) {
            int x = p.getX() - origin.getX();
            int y = p.getY() - origin.getY();
            int z = p.getZ() - origin.getZ();
            boolean wall = x == 0 || x == end || y == 0 || y == end || z == 0 || z == end;
            require(Room.at(p) == room.id(), "bad room key");
            require(level.getBlockState(p).is(PocketBoxes.hardWall) == wall, "invalid shell");
        }
        require(room.entrance(level) != null, "no entrance");
        int mid = end / 2;
        BlockPos center = origin.offset(mid, mid, mid);
        for (Direction face : Direction.values()) {
            int distance = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? mid : end - mid;
            BlockPos wall = center.relative(face.getOpposite(), distance);
            int joins = WallConnections.scan(level, wall, PocketBoxes.hardWall);
            require(WallConnections.mask(joins, face) == 15, "seam in " + face + " surface");
        }
        int corner = WallConnections.scan(level, origin.offset(1, 0, 1), PocketBoxes.hardWall);
        require(WallConnections.mask(corner, Direction.UP) == 6, "missing floor trim");
        Block normal = PocketBoxes.BLOCKS.get("pocket_box_wall");
        place(level, center, normal);
        place(level, center.east(), normal);
        int joins = WallConnections.scan(level, center, normal);
        require(WallConnections.mask(joins, Direction.NORTH) == 8, "incorrect north face");
        require(WallConnections.mask(joins, Direction.SOUTH) == 2, "incorrect south face");
        place(level, center.east(), PocketBoxes.hardWall);
        require(WallConnections.scan(level, center, normal) == 0, "different wall types joined");
        level.removeBlock(center.east(), false);
        level.removeBlock(center, false);
    }

    private static void place(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
