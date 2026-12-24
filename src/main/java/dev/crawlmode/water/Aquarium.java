package dev.crawlmode.water;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;

public final class Aquarium {
    private Aquarium() {}

    public static void stock(ServerLevel level, Cell cell) {
        for (FloorTemplate.Dweller dweller : cell.template().dwellers()) {
            if (BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(dweller.entity())).create(level, EntitySpawnReason.STRUCTURE)
                    instanceof Mob fish) {
                BlockPos at = new BlockPos(cell.pos().originX() + dweller.at().x(), FloorLayout.FLOOR_Y + dweller.at().y(),
                        cell.pos().originZ() + dweller.at().z());
                fish.snapTo(at, level.getRandom().nextFloat() * 360, 0);
                fish.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
                fish.setPersistenceRequired();
                fish.setPermanentlyInvulnerable(true);
                fish.setSilent(true);
                level.addFreshEntity(fish);
            }
        }
    }
}
