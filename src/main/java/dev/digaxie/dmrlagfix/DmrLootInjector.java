package dev.digaxie.dmrlagfix;

import dmr.DragonMounts.registry.DragonArmorRegistry;
import dmr.DragonMounts.registry.DragonBreedsRegistry;
import dmr.DragonMounts.server.events.LootTableInject;
import dmr.DragonMounts.types.armor.DragonArmor;
import dmr.DragonMounts.types.dragonBreeds.IDragonBreed;
import dmr.DragonMounts.types.dragonBreeds.IDragonBreed.LootTableEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;

final class DmrLootInjector {
    private DmrLootInjector() {}

    static int apply(ReloadableServerRegistries.Holder registries) {
        int pools = injectBreedPools(registries);
        return pools + injectArmorPools(registries);
    }

    private static int injectBreedPools(ReloadableServerRegistries.Holder registries) {
        int pools = 0;

        for (IDragonBreed breed : DragonBreedsRegistry.getDragonBreeds()) {
            if (breed.isHybrid()) {
                continue;
            }

            for (LootTableEntry entry : breed.getLootTable()) {
                var tableKey = ResourceKey.create(Registries.LOOT_TABLE, entry.table());
                LootTable table = registries.getLootTable(tableKey);
                if (table == LootTable.EMPTY) {
                    continue;
                }

                LootPool basePool = LootTableInject.injectEggLoot(breed, entry, null);
                replacePool(table, basePool);
                pools++;

                for (IDragonBreed.Variant variant : breed.getVariants()) {
                    LootPool variantPool = LootTableInject.injectEggLoot(breed, entry, variant);
                    replacePool(table, variantPool);
                    pools++;
                }
            }
        }

        return pools;
    }

    private static int injectArmorPools(ReloadableServerRegistries.Holder registries) {
        int pools = 0;

        for (DragonArmor armor : DragonArmorRegistry.getDragonArmors()) {
            for (LootTableEntry entry : armor.getLootTable()) {
                var tableKey = ResourceKey.create(Registries.LOOT_TABLE, entry.table());
                LootTable table = registries.getLootTable(tableKey);
                if (table == LootTable.EMPTY) {
                    continue;
                }

                replacePool(table, LootTableInject.injectArmorLoot(armor, entry));
                pools++;
            }
        }

        return pools;
    }

    private static void replacePool(LootTable table, LootPool pool) {
        if (table.getPool(pool.getName()) != null) {
            table.removePool(pool.getName());
        }
        table.addPool(pool);
    }
}
