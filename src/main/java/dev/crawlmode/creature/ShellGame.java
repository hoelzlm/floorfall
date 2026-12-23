package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class ShellGame extends Signature {
    private static final double APART = 4;
    private static final int LAST_WARNING = 20;

    private final List<Mob> decoys = new ArrayList<>();

    ShellGame(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        burst(level, mob.getBoundingBox().getCenter(), 6, 0.8);
    }

    @Override
    void strike(ServerLevel level) {
        List<Vec3> places = Scattered.over(boss.openSpots(level), ability.specials().count() + 1, APART, mob.getRandom()::nextInt).stream()
                .map(this::on).filter(place -> level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(place))).toList();
        burst(level, mob.getBoundingBox().getCenter(), 40, 0.8);
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            if (i == 0) {
                mob.snapTo(place.x, place.y, place.z, mob.getYRot(), 0);
            } else {
                decoys.add(decoyAt(level, place));
            }
            burst(level, place.add(0, 1.5, 0), 30, 0.7);
        }
    }

    private Mob decoyAt(ServerLevel level, Vec3 place) {
        CrawlCreature decoy = (CrawlCreature) mob.getType().create(level, EntitySpawnReason.EVENT);
        decoy.snapTo(place.x, place.y, place.z, mob.getYRot(), 0);
        decoy.setCustomName(mob.getCustomName());
        decoy.setCustomNameVisible(true);
        Allegiance.adopt(mob, decoy);
        decoy.addTag(BossDriver.TAG_DECOY);
        decoy.setNoAi(true);
        decoy.setHealth(1);
        decoy.show(new BossLook(BossLook.Mood.FIGHTING, boss.phase(), false, true));
        level.addFreshEntity(decoy);
        return decoy;
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        mob.getNavigation().stop();
        LivingEntity target = mob.getTarget();
        if (target != null) {
            boss.faceTowards(target.position());
            decoys.forEach(decoy -> BossDriver.turn(decoy, target.position()));
        }
        for (Mob decoy : List.copyOf(decoys)) {
            if (!decoy.isAlive()) {
                decoys.remove(decoy);
                throwFrom(level, decoy);
                vanish(level, decoy);
            }
        }
        if (tick == ability.active() - LAST_WARNING) {
            mob.playSound(SoundEvents.TRIDENT_RETURN, 2, 0.8F);
        } else if (tick == ability.active() - 1) {
            throwFrom(level, mob);
            decoys.forEach(decoy -> throwFrom(level, decoy));
        }
    }

    private void throwFrom(ServerLevel level, Mob thrower) {
        LivingEntity target = mob.getTarget();
        if (target != null) {
            Vec3 from = AbilityDriver.muzzle(thrower);
            AbilityMissile.launch(level, mob, ability, from,
                    target.getBoundingBox().getCenter().subtract(from).normalize().scale(ability.speed()));
        }
    }

    private void vanish(ServerLevel level, Mob decoy) {
        burst(level, decoy.getBoundingBox().getCenter(), 25, 0.6);
        decoy.discard();
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        decoys.forEach(decoy -> vanish(level, decoy));
        decoys.clear();
    }
}
