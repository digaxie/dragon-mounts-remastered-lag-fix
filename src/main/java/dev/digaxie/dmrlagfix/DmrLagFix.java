package dev.digaxie.dmrlagfix;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(DmrLagFix.MOD_ID)
public final class DmrLagFix {
    public static final String MOD_ID = "dmr_lag_fix";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public DmrLagFix(IEventBus modBus, ModContainer container) {
        NeoForge.EVENT_BUS.addListener(DmrReloadLifecycle::onAddReloadListener);
        NeoForge.EVENT_BUS.addListener(DmrReloadLifecycle::onServerAboutToStart);

        if (!FMLLoader.isProduction()) {
            registerDevelopmentTests(modBus, container);
        }

        LOGGER.info("DMR Lag Fix loaded; legacy server rebuilds will be replaced by reload-lifecycle initialization");
    }

    private static void registerDevelopmentTests(IEventBus modBus, ModContainer container) {
        try {
            Class<?> bootstrap = Class.forName("dev.digaxie.dmrlagfix.tests.DmrLagFixTestBootstrap");
            bootstrap.getMethod("register", IEventBus.class, ModContainer.class).invoke(null, modBus, container);
        } catch (ClassNotFoundException ignored) {
            // Test classes are intentionally absent from the production artifact.
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to initialize DMR Lag Fix development tests", exception);
        }
    }
}
