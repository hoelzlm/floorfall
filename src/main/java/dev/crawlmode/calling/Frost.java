package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class Frost {
    private static final TagKey<DamageType> SPELL =
            TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spell"));
    private static final String FROZEN = "frozen_until";
    private static final ParticleOptions ICE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());

    private final Crew crew;

    private Frost(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        Frost frost = new Frost(crew);
        NeoForge.EVENT_BUS.addListener(frost::onSpell);
        NeoForge.EVENT_BUS.addListener(frost::onBlow);
    }

    private void onSpell(LivingDamageEvent.Post event) {
        LivingEntity monster = event.getEntity();
        if (Monsters.isMonster(monster) && monster.isAlive() && event.getSource().is(SPELL)) {
            crew.passive(event.getSource().getEntity(), Passive.Frost.class).ifPresent(frost -> freeze(monster, frost));
        }
    }

    private static void freeze(LivingEntity monster, Passive.Frost frost) {
        if (Holds.hold(monster, frost.seconds())) {
            int ticks = Clock.ticks(Monsters.isBoss(monster) ? frost.seconds() * Passive.BOSS_SHARE : frost.seconds());
            Holds.rest(monster, FROZEN, ticks);
            monster.setTicksFrozen(monster.getTicksRequiredToFreeze() + 2 * ticks);
            Show.puff((ServerLevel) monster.level(), ICE, Targets.middle(monster), 24, 0.4, 0.02);
            Show.sound(monster, SoundEvents.PLAYER_HURT_FREEZE, 1, 0.8F);
        }
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        LivingEntity monster = event.getEntity();
        DamageSource source = event.getSource();
        if (!Monsters.isMonster(monster) || source.is(SPELL) || source.is(Passives.CALLING_DAMAGE) || !Holds.isRunning(monster, FROZEN)) {
            return;
        }
        crew.passive(source.getEntity(), Passive.Frost.class).filter(frost -> !frost.lasts()).ifPresent(frost -> {
            ServerPlayer crawler = (ServerPlayer) source.getEntity();
            Holds.end(monster, FROZEN);
            Holds.release(monster);
            monster.setTicksFrozen(0);
            crew.later().in(1, () -> shatter(crawler, monster, frost));
        });
    }

    private static void shatter(ServerPlayer crawler, LivingEntity ice, Passive.Frost frost) {
        Vec3 at = Targets.middle(ice);
        List<LivingEntity> near = Targets.monstersInTheOpen(crawler.level(), at, frost.radius());
        Passives.hurtOthers(crawler, null, at, frost.radius(), frost.shatter());
        if (frost.spreads()) {
            near.stream().filter(monster -> monster != ice && monster.isAlive()).forEach(monster -> freeze(monster, frost));
        }
        Show.puff(crawler.level(), ICE, at, 80, 0.5, 0.3);
        Show.sound(crawler.level(), at, SoundEvents.GLASS_BREAK, 1.6F, 0.6F);
    }
}
