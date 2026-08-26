package dev.digaxie.dmrlagfix.tests;

import dev.digaxie.dmrlagfix.DmrLagFix;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.testframework.conf.FrameworkConfiguration;
import net.neoforged.testframework.conf.MissingDescriptionAction;

public final class DmrLagFixTestBootstrap {
    private DmrLagFixTestBootstrap() {}

    public static void register(IEventBus modBus, ModContainer container) {
        FrameworkConfiguration.builder(ResourceLocation.fromNamespaceAndPath(DmrLagFix.MOD_ID, "tests"))
                .onMissingDescription(MissingDescriptionAction.WARNING)
                .build()
                .create()
                .init(modBus, container);
    }
}
