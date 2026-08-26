package dev.digaxie.dmrlagfix.tests;

import com.mojang.authlib.GameProfile;
import dev.digaxie.dmrlagfix.mixin.ServerAdvancementManagerAccessor;
import dmr.DragonMounts.DMR;
import dmr.DragonMounts.config.ServerConfig;
import dmr.DragonMounts.network.packets.SyncDataPackPacket;
import dmr.DragonMounts.registry.DragonArmorRegistry;
import dmr.DragonMounts.registry.DragonBreathRegistry;
import dmr.DragonMounts.registry.DragonBreedsRegistry;
import dmr.DragonMounts.types.DataPackHandler;
import java.lang.reflect.Proxy;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.ExtendedGameTestHelper;

@PrefixGameTestTemplate(false)
@ForEachTest(groups = "Lifecycle")
public final class DmrLifecycleGameTests {
    private DmrLifecycleGameTests() {}

    @EmptyTemplate(floor = true)
    @GameTest(timeoutTicks = 400)
    @TestHolder
    public static void derivedStateExistsBeforePlayerJoin(ExtendedGameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var manager = server.getAdvancements();

        require(helper, DragonBreedsRegistry.hasDragonBreed("fire"), "Fire breed mirror was not initialized");
        require(helper, DragonArmorRegistry.hasDragonArmor("diamond"), "Diamond armor mirror was not initialized");
        require(helper, DragonBreathRegistry.hasBreathType("fire"), "Fire breath mirror was not initialized");

        AdvancementHolder egg = manager.get(DMR.id("dragon_egg_fire"));
        AdvancementHolder hatch = manager.get(DMR.id("hatch_egg_fire"));
        AdvancementHolder hybrid = manager.get(DMR.id("find_hybrid"));
        require(helper, egg != null, "Generated fire egg advancement is missing");
        require(helper, hatch != null, "Generated fire hatch advancement is missing");
        require(helper, hybrid != null, "Generated hybrid advancement is missing");
        require(helper, manager.tree().get(egg) != null, "Fire egg holder is absent from the advancement tree");
        require(helper, manager.tree().get(hatch) != null, "Fire hatch holder is absent from the advancement tree");
        require(helper, manager.tree().get(hybrid) != null, "Hybrid holder is absent from the advancement tree");

        var desertPyramid = server.reloadableRegistries()
                .getLootTable(ResourceKey.create(
                        Registries.LOOT_TABLE, ResourceLocation.parse("minecraft:chests/desert_pyramid")));
        require(helper, desertPyramid.getPool("fire-egg") != null, "Fire egg loot pool is missing");
        require(helper, desertPyramid.getPool("diamond-armor") != null, "Diamond armor loot pool is missing");

        boolean hasBlankEgg = server.getRecipeManager().getRecipes().stream()
                .anyMatch(recipe -> recipe.id().equals(DMR.id("blank_egg")));
        require(
                helper,
                hasBlankEgg == ServerConfig.ENABLE_BLANK_EGG,
                "Blank egg recipe does not match the loaded server config");

        helper.succeed();
    }

    @EmptyTemplate(floor = true)
    @GameTest(timeoutTicks = 400)
    @TestHolder
    public static void legacyServerRunAndServerboundPacketAreInert(ExtendedGameTestHelper helper) {
        var level = helper.getLevel();
        var manager = level.getServer().getAdvancements();
        var accessor = (ServerAdvancementManagerAccessor) (Object) manager;
        var mapBefore = accessor.dmrLagFix$getAdvancements();
        AdvancementHolder holderBefore = manager.get(DMR.id("dragon_egg_fire"));
        var nodeBefore = manager.tree().get(holderBefore);
        int nodeCountBefore = manager.tree().nodes().size();

        DataPackHandler.run(level);
        require(helper, accessor.dmrLagFix$getAdvancements() == mapBefore, "Server run replaced the advancement map");
        require(helper, manager.get(DMR.id("dragon_egg_fire")) == holderBefore, "Server run replaced a holder");
        require(helper, manager.tree().get(holderBefore) == nodeBefore, "Server run replaced a tree node");
        require(helper, manager.tree().nodes().size() == nodeCountBefore, "Server run changed the tree size");

        var profile = new GameProfile(UUID.randomUUID(), "dmr-lag-fix-packet-test");
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        IPayloadContext serverboundContext = (IPayloadContext) Proxy.newProxyInstance(
                IPayloadContext.class.getClassLoader(),
                new Class<?>[] {IPayloadContext.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("flow")) {
                        return PacketFlow.SERVERBOUND;
                    }
                    if (method.getName().equals("player")) {
                        return player;
                    }
                    throw new AssertionError("Unexpected payload-context call: " + method.getName());
                });

        new SyncDataPackPacket().handle(serverboundContext, player);
        require(helper, accessor.dmrLagFix$getAdvancements() == mapBefore, "Serverbound packet replaced the map");
        require(helper, manager.get(DMR.id("dragon_egg_fire")) == holderBefore, "Serverbound packet replaced a holder");
        require(helper, manager.tree().get(holderBefore) == nodeBefore, "Serverbound packet replaced a node");
        require(helper, manager.tree().nodes().size() == nodeCountBefore, "Serverbound packet changed tree size");

        helper.succeed();
    }

    @EmptyTemplate(floor = true)
    @GameTest(timeoutTicks = 1200)
    @TestHolder
    public static void datapackReloadRebuildsStagedState(ExtendedGameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var managerBefore = server.getAdvancements();
        var accessorBefore = (ServerAdvancementManagerAccessor) (Object) managerBefore;
        var mapBefore = accessorBefore.dmrLagFix$getAdvancements();

        server.reloadResources(server.getPackRepository().getSelectedIds())
                .whenComplete((ignored, error) -> server.execute(() -> {
                    if (error != null) {
                        helper.fail("Datapack reload failed: " + error);
                        return;
                    }

                    var managerAfter = server.getAdvancements();
                    var accessorAfter = (ServerAdvancementManagerAccessor) (Object) managerAfter;
                    AdvancementHolder egg = managerAfter.get(DMR.id("dragon_egg_fire"));
                    AdvancementHolder hatch = managerAfter.get(DMR.id("hatch_egg_fire"));
                    AdvancementHolder hybrid = managerAfter.get(DMR.id("find_hybrid"));

                    require(helper, accessorAfter.dmrLagFix$getAdvancements() != mapBefore, "Reload reused stale map");
                    require(helper, egg != null && managerAfter.tree().get(egg) != null, "Reload lost fire egg advancement");
                    require(helper, hatch != null && managerAfter.tree().get(hatch) != null, "Reload lost fire hatch advancement");
                    require(helper, hybrid != null && managerAfter.tree().get(hybrid) != null, "Reload lost hybrid advancement");
                    require(helper, DragonBreedsRegistry.hasDragonBreed("fire"), "Reload lost fire breed mirror");
                    require(helper, DragonArmorRegistry.hasDragonArmor("diamond"), "Reload lost diamond armor mirror");

                    var desertPyramid = server.reloadableRegistries()
                            .getLootTable(ResourceKey.create(
                                    Registries.LOOT_TABLE,
                                    ResourceLocation.parse("minecraft:chests/desert_pyramid")));
                    require(helper, desertPyramid.getPool("fire-egg") != null, "Reload lost fire egg loot pool");
                    require(helper, desertPyramid.getPool("diamond-armor") != null, "Reload lost diamond armor pool");
                    helper.succeed();
                }));
    }

    private static void require(ExtendedGameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }
}
