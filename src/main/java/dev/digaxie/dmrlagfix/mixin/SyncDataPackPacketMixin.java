package dev.digaxie.dmrlagfix.mixin;

import dmr.DragonMounts.network.packets.SyncDataPackPacket;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SyncDataPackPacket.class, remap = false)
abstract class SyncDataPackPacketMixin {
    @Inject(
            method = "handle(Lnet/neoforged/neoforge/network/handling/IPayloadContext;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At(value = "HEAD", remap = false),
            cancellable = true,
            require = 1,
            remap = false)
    private void dmrLagFix$rejectServerbound(
            IPayloadContext context, Player player, CallbackInfo callback) {
        if (context.flow().isServerbound()) {
            callback.cancel();
        }
    }
}
