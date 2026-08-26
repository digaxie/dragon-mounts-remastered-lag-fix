package dev.digaxie.dmrlagfix.mixin;

import dmr.DragonMounts.server.events.LootTableInject;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LootTableInject.class, remap = false)
abstract class LootTableInjectMixin {
    @Inject(
            method = "onLootLoad(Lnet/neoforged/neoforge/event/LootTableLoadEvent;)V",
            at = @At(value = "HEAD", remap = false),
            cancellable = true,
            require = 1,
            remap = false)
    private static void dmrLagFix$disableLegacyLootInjection(LootTableLoadEvent event, CallbackInfo callback) {
        callback.cancel();
    }
}
