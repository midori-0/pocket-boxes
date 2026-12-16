package dev.pocketboxes.world;

import dev.pocketboxes.block.Tier;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Only the server thread reads or changes exterior addresses. */
public final class RoomDirectory extends SavedData {
    private static final Factory<RoomDirectory> FACTORY = new Factory<>(RoomDirectory::new, RoomDirectory::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private final Int2ObjectOpenHashMap<Address> rooms = new Int2ObjectOpenHashMap<>();
    private int next = 1;

    private record Address(Tier tier, GlobalPos box) {
        boolean matches(ResourceKey<Level> world, BlockPos pos) {
            return box != null && box.dimension() == world && box.pos().equals(pos);
        }
    }

    public static RoomDirectory get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "pocketboxes_rooms");
    }

    public GlobalPos exterior(int id) {
        Address address = rooms.get(id);
        return address == null ? null : address.box();
    }

    public int attach(int id, ResourceKey<Level> world, BlockPos pos, Tier tier) {
        Address address = rooms.get(id);
        if (address != null && address.tier == tier && address.matches(world, pos)) return id;
        // A duplicated stack must never take over another placed box.
        if (address == null || address.box != null || address.tier != tier) {
            if (next == Integer.MAX_VALUE) throw new IllegalStateException("Room address space exhausted");
            id = next++;
        }
        rooms.put(id, new Address(tier, GlobalPos.of(world, pos.immutable())));
        setDirty();
        return id;
    }

    public void detach(int id, ResourceKey<Level> world, BlockPos pos) {
        Address address = rooms.get(id);
        if (address != null && address.matches(world, pos)) {
            rooms.put(id, new Address(address.tier, null));
            setDirty();
        }
    }

    private static RoomDirectory load(CompoundTag data, HolderLookup.Provider provider) {
        RoomDirectory directory = new RoomDirectory();
        for (Tag value : data.getList("Rooms", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) value;
            int id = entry.getInt("Id");
            GlobalPos pos = entry.contains("Box") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Box")).getOrThrow() : null;
            directory.rooms.put(id, new Address(Tier.valueOf(entry.getString("Tier")), pos));
            directory.next = Math.max(directory.next, id + 1);
        }
        return directory;
    }

    @Override
    public CompoundTag save(CompoundTag data, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        rooms.int2ObjectEntrySet().fastForEach(entry -> {
            CompoundTag value = new CompoundTag();
            value.putInt("Id", entry.getIntKey());
            Address address = entry.getValue();
            value.putString("Tier", address.tier.name());
            if (address.box != null) value.put("Box", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, address.box).getOrThrow());
            list.add(value);
        });
        data.put("Rooms", list);
        return data;
    }
}
