package dev.digaxie.dmrlagfix.mixin;

import dmr.DragonMounts.types.DataPackHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DataPackHandler.class, remap = false)
abstract class DataPackHandlerMixin {
    @Inject(
            method = "run(Lnet/minecraft/world/level/LevelAccessor;)V",
            at = @At(value = "HEAD", remap = false),
            cancellable = true,
            require = 1,
            remap = false)
    private static void dmrLagFix$disableLegacyServerRun(LevelAccessor level, CallbackInfo callback) {
        if (level instanceof ServerLevel) {
            callback.cancel();
        }
    }
}
