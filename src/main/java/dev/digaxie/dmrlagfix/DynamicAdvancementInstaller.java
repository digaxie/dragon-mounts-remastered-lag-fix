package dev.digaxie.dmrlagfix;

import com.google.common.collect.ImmutableMap;
import dev.digaxie.dmrlagfix.mixin.ServerAdvancementManagerAccessor;
import dmr.DragonMounts.DMR;
import dmr.DragonMounts.registry.DragonBreedsRegistry;
import dmr.DragonMounts.registry.ModComponents;
import dmr.DragonMounts.registry.ModCriterionTriggers;
import dmr.DragonMounts.registry.ModItems;
import dmr.DragonMounts.server.advancement.HatchTrigger;
import dmr.DragonMounts.server.items.DragonEggItemBlock;
import dmr.DragonMounts.server.items.DragonSpawnEgg;
import dmr.DragonMounts.types.dragonBreeds.IDragonBreed;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.TreeNodePosition;
import net.minecraft.advancements.critereon.InventoryChangeTrigger.TriggerInstance;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;

final class DynamicAdvancementInstaller {
    private DynamicAdvancementInstaller() {}

    static int install(ServerAdvancementManager manager) {
        var generated = new LinkedHashMap<ResourceLocation, AdvancementHolder>();
        AdvancementHolder main = requireAdvancement(manager, DMR.id("main"));
        AdvancementHolder findEgg = requireAdvancement(manager, DMR.id("find_egg"));

        List<ItemPredicate> hybridEggs = new ArrayList<>();
        for (IDragonBreed breed : DragonBreedsRegistry.getDragonBreeds()) {
            if (!breed.isHybrid() || breed.getLootTable().isEmpty()) {
                continue;
            }

            hybridEggs.add(ItemPredicate.Builder.item()
                    .of(ModItems.DRAGON_EGG_BLOCK_ITEM.get())
                    .hasComponents(DataComponentPredicate.builder()
                            .expect(ModComponents.DRAGON_BREED.get(), breed.getId())
                            .build())
                    .build());
        }

        AdvancementHolder findHybrid = Advancement.Builder.advancement()
                .parent(main)
                .display(
                        DragonEggItemBlock.getDragonEggStack(DragonBreedsRegistry.getDragonBreed("amethyst")),
                        Component.translatable("dmr.advancements.find_hybrid_egg.title"),
                        Component.translatable("dmr.advancements.find_hybrid_egg.description"),
                        null,
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion(
                        "obtained_hybrid_egg", TriggerInstance.hasItems(hybridEggs.toArray(new ItemPredicate[0])))
                .build(DMR.id("find_hybrid"));
        generated.put(findHybrid.id(), findHybrid);

        for (IDragonBreed breed : DragonBreedsRegistry.getDragonBreeds()) {
            if (breed.isHybrid() || breed.getLootTable().isEmpty()) {
                continue;
            }

            AdvancementHolder egg = Advancement.Builder.advancement()
                    .parent(findEgg)
                    .display(
                            DragonEggItemBlock.getDragonEggStack(breed),
                            Component.translatable(
                                    "dmr.advancements.dragon_egg.title",
                                    Component.translatable("block.dmr.dragon_egg." + breed.getId())),
                            Component.translatable(
                                    "dmr.advancements.dragon_egg.description",
                                    Component.translatable("block.dmr.dragon_egg." + breed.getId())),
                            null,
                            AdvancementType.TASK,
                            true,
                            true,
                            true)
                    .addCriterion(
                            "obtained_dragon_egg",
                            TriggerInstance.hasItems(ItemPredicate.Builder.item()
                                    .of(ModItems.DRAGON_EGG_BLOCK_ITEM.get())
                                    .hasComponents(DataComponentPredicate.builder()
                                            .expect(ModComponents.DRAGON_BREED.get(), breed.getId())
                                            .build())
                                    .build()))
                    .build(DMR.id("dragon_egg_" + breed.getId()));

            AdvancementHolder hatch = Advancement.Builder.advancement()
                    .parent(egg)
                    .display(
                            DragonSpawnEgg.create(breed),
                            Component.translatable(
                                    "dmr.advancements.hatch_egg.title",
                                    Component.translatable("dmr.dragon_breed." + breed.getId())),
                            Component.translatable(
                                    "dmr.advancements.hatch_egg.description",
                                    Component.translatable("dmr.dragon_breed." + breed.getId())),
                            null,
                            AdvancementType.CHALLENGE,
                            true,
                            true,
                            false)
                    .addCriterion(
                            "hatch_dragon_egg",
                            new Criterion<>(
                                    ModCriterionTriggers.HATCH_TRIGGER.get(),
                                    HatchTrigger.HatchTriggerInstance.test(breed.getId())))
                    .build(DMR.id("hatch_egg_" + breed.getId()));

            generated.put(egg.id(), egg);
            generated.put(hatch.id(), hatch);
        }

        var accessor = (ServerAdvancementManagerAccessor) (Object) manager;
        var allAdvancements = new LinkedHashMap<>(accessor.dmrLagFix$getAdvancements());
        allAdvancements.putAll(generated);

        var snapshot = ImmutableMap.copyOf(allAdvancements);
        accessor.dmrLagFix$setAdvancements(snapshot);

        manager.tree().clear();
        manager.tree().addAll(snapshot.values());
        for (AdvancementNode root : manager.tree().roots()) {
            if (root.holder().value().display().isPresent()) {
                TreeNodePosition.run(root);
            }
        }

        return generated.size();
    }

    private static AdvancementHolder requireAdvancement(
            ServerAdvancementManager manager, ResourceLocation id) {
        AdvancementHolder advancement = manager.get(id);
        if (advancement == null) {
            throw new IllegalStateException("DMR base advancement is missing: " + id);
        }
        return advancement;
    }
}
