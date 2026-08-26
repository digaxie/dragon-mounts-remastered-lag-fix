package dev.digaxie.dmrlagfix.mixin;

import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerAdvancementManager.class)
public interface ServerAdvancementManagerAccessor {
    @Accessor("advancements")
    Map<ResourceLocation, AdvancementHolder> dmrLagFix$getAdvancements();

    @Accessor("advancements")
    void dmrLagFix$setAdvancements(Map<ResourceLocation, AdvancementHolder> advancements);
}
