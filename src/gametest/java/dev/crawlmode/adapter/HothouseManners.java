package dev.crawlmode.adapter;

import dev.crawlmode.creature.CrawlCreature;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class HothouseManners {
    private static final double KEEPS_AWAY = 4;
    private static final double STEPS_IN = 1.4;
    private static final int JUMPS_EVERY = 12;

    private HothouseManners() {}

    static Optional<Vec3> answer(ServerPlayer crawler, CrawlCreature enemy, Vec3 off) {
        if (enemy.isWindingUp()) {
            return switch (enemy.act().orElseThrow()) {
                case HOTHOUSE_CLAMP, HOTHOUSE_SWALLOW -> off.length() < KEEPS_AWAY + enemy.getBbWidth() / 2 ? Optional.of(off) : Optional.empty();
                case HOTHOUSE_SHEAR -> off.length() > STEPS_IN ? Optional.of(off.scale(-1)) : Optional.empty();
                case HOTHOUSE_LATCH, HOTHOUSE_SCENT -> Optional.of(new Vec3(-off.z, 0, off.x));
                default -> Optional.empty();
            };
        }
        return switch (enemy.act().orElseThrow()) {
            case HOTHOUSE_SHELTER -> Optional.of(new Vec3(-off.z, 0, off.x).add(off.scale(-0.3)));
            case HOTHOUSE_LATCH -> {
                if (crawler.tickCount % JUMPS_EVERY == 0) {
                    crawler.jumpFromGround();
                }
                yield Optional.empty();
            }
            default -> Optional.empty();
        };
    }
}
