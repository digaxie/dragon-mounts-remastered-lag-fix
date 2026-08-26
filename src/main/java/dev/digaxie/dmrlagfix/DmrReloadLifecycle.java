package dev.digaxie.dmrlagfix;

import dmr.DragonMounts.DMR;
import dmr.DragonMounts.config.ServerConfig;
import dmr.DragonMounts.registry.DragonArmorRegistry;
import dmr.DragonMounts.registry.DragonBreathRegistry;
import dmr.DragonMounts.registry.DragonBreedsRegistry;
import dmr.DragonMounts.types.DataPackHandler;
import dmr.DragonMounts.types.armor.DragonArmor;
import dmr.DragonMounts.types.breath.DragonBreathType;
import dmr.DragonMounts.types.dragonBreeds.DragonBreed;
import dmr.DragonMounts.types.dragonBreeds.IDragonBreed;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

public final class DmrReloadLifecycle {
    private DmrReloadLifecycle() {}

    public static void onAddReloadListener(AddReloadListenerEvent event) {
        RegistryAccess registryAccess = event.getRegistryAccess();
        ReloadableServerResources serverResources = event.getServerResources();

        event.addListener((ResourceManagerReloadListener) resourceManager -> {
            int breedCount = refreshRegistryMirrors(registryAccess);
            int generatedAdvancements = DynamicAdvancementInstaller.install(serverResources.getAdvancements());

            if (ServerConfig.MOD_CONFIG_SPEC.isLoaded()) {
                applyServerResources(serverResources.fullRegistries(), serverResources.getRecipeManager());
            }

            DmrLagFix.LOGGER.info(
                    "Prepared DMR reload state: {} breeds (including hybrids), {} generated advancements",
                    breedCount,
                    generatedAdvancements);
        });
    }

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        applyServerResources(
                event.getServer().reloadableRegistries(), event.getServer().getRecipeManager());
        DmrLagFix.LOGGER.info("Applied initial DMR loot and recipe state before world startup");
    }

    static int refreshRegistryMirrors(RegistryAccess registryAccess) {
        Registry<DragonBreed> breedRegistry = registryAccess.registryOrThrow(DataPackHandler.BREEDS_KEY);
        Registry<DragonArmor> armorRegistry = registryAccess.registryOrThrow(DataPackHandler.ARMORS_KEY);
        Registry<DragonBreathType> breathRegistry = registryAccess.registryOrThrow(DataPackHandler.BREATH_TYPES_KEY);

        List<DragonArmor> armors = new ArrayList<>();
        List<IDragonBreed> breeds = new ArrayList<>();
        List<DragonBreathType> breathTypes = new ArrayList<>();

        for (Entry<ResourceKey<DragonArmor>, DragonArmor> entry : armorRegistry.entrySet()) {
            DragonArmor armor = entry.getValue();
            armor.setId(entry.getKey().location().getPath());
            armors.add(armor);
        }
        DragonArmorRegistry.setArmors(armors);

        for (Entry<ResourceKey<DragonBreathType>, DragonBreathType> entry : breathRegistry.entrySet()) {
            DragonBreathType breathType = entry.getValue();
            breathType.setId(entry.getKey().location().getPath());
            breathTypes.add(breathType);
        }
        DragonBreathRegistry.setBreathTypes(breathTypes);

        for (Entry<ResourceKey<DragonBreed>, DragonBreed> entry : breedRegistry.entrySet()) {
            DragonBreed breed = entry.getValue();
            breed.setId(entry.getKey().location().getPath());
            breeds.add(breed);
        }
        DragonBreedsRegistry.setBreeds(breeds);
        DragonBreedsRegistry.registerHybrids();

        return DragonBreedsRegistry.getDragonBreeds().size();
    }

    static void applyServerResources(
            ReloadableServerRegistries.Holder registries, RecipeManager recipeManager) {
        int lootPools = DmrLootInjector.apply(registries);

        if (!ServerConfig.ENABLE_BLANK_EGG) {
            recipeManager.replaceRecipes(recipeManager.getRecipes().stream()
                    .filter(recipe -> !recipe.id().equals(DMR.id("blank_egg")))
                    .toList());
        }

        DmrLagFix.LOGGER.debug("Applied {} DMR-derived loot pools", lootPools);
    }
}
