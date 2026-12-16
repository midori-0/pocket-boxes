package dev.pocketboxes.test;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.block.BoxEntity;
import dev.pocketboxes.block.OutletEntity;
import dev.pocketboxes.block.Tier;
import dev.pocketboxes.sim.PocketWorker;
import dev.pocketboxes.world.Room;
import dev.pocketboxes.world.RoomDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.storage.LevelResource;

import java.util.ArrayList;
import java.util.List;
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
            System.out.println("POCKET BOXES PASS: recipes, four shells, hopper, partial insertion, save, fluid, energy, "
                    + independentTicks + " independent main ticks");
            server.halt(false);
        }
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
    }

    private static void place(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
