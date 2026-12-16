package dev.pocketboxes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pocketboxes.sim.PocketWorker;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Shadow public abstract MinecraftServer getServer();

    @WrapMethod(method = "placeNewPlayer")
    private void pocketboxes$join(Connection connection, ServerPlayer player, CommonListenerCookie cookie,
                                  Operation<Void> original) {
        PocketWorker.exclusive(getServer(), () -> original.call(connection, player, cookie));
    }
}
