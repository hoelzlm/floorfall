package dev.crawlmode.calling;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Fans {
    private static final double THROWN_FROM = 6;
    private static final int SLOW = 2;
    private static final int THINGS = 6;
    private static final ParticleOptions TOMATO = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState());
    private static final ParticleOptions PIANO = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NOTE_BLOCK.defaultBlockState());

    private final Crew crew;

    private Fans(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        NeoForge.EVENT_BUS.addListener(new Fans(crew)::onTick);
    }

    private void onTick(PlayerTickEvent.Post event) {
        crew.passive(event.getEntity(), Passive.Crowd.class)
                .filter(crowd -> event.getEntity().tickCount % Clock.ticks(crowd.every()) == 0).ifPresent(crowd -> {
                    ServerPlayer crawler = (ServerPlayer) event.getEntity();
                    List<LivingEntity> foes = Targets.monstersInTheOpen(crawler.level(), crawler.getEyePosition(), crowd.reach()).stream()
                            .filter(monster -> isFighting(monster, crawler))
                            .sorted(Comparator.comparingDouble(crawler::distanceToSqr)).toList();
                    if (!foes.isEmpty() && !crew.hooks().isChoosing(crawler.getUUID())) {
                        perform(crawler, foes, crowd, crowd.things(crew.hooks().viewers(crawler.getUUID())));
                    }
                });
    }

    private static boolean isFighting(LivingEntity monster, ServerPlayer crawler) {
        return monster.getLastHurtByMob() == crawler || monster instanceof Mob mob && mob.getTarget() == crawler;
    }

    private static void perform(ServerPlayer crawler, List<LivingEntity> foes, Passive.Crowd crowd, int things) {
        if (crowd.pile() > 0) {
            Vec3 at = Targets.middle(foes.getFirst());
            fall(crawler, PIANO, at);
            Passives.hurtOthers(crawler, null, at, crowd.pile(), crowd.power() * things);
            Show.sound(crawler.level(), at, SoundEvents.ANVIL_LAND, 1.4F, 0.5F);
            Show.sound(crawler.level(), at, SoundEvents.NOTE_BLOCK_HARP.value(), 2, 0.6F);
            return;
        }
        for (int i = 0; i < things; i++) {
            LivingEntity foe = foes.get(i % foes.size());
            Item thing = thing(crawler.getRandom().nextInt(THINGS));
            fall(crawler, crowd.sticky() > 0 ? TOMATO : new ItemParticleOption(ParticleTypes.ITEM, thing), Targets.middle(foe));
            foe.hurtServer(crawler.level(), Passives.harm(crawler.level(), crawler), (float) crowd.power());
            if (crowd.sticky() > 0) {
                foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Clock.ticks(crowd.sticky()), SLOW));
            }
            Show.sound(crawler.level(), foe.position(), SoundEvents.SLIME_BLOCK_BREAK, 1, 1.2F);
        }
    }

    private static Item thing(int which) {
        return switch (which) {
            case 0 -> Items.APPLE;
            case 1 -> Items.EGG;
            case 2 -> Items.LEATHER_BOOTS;
            case 3 -> Items.BREAD;
            case 4 -> Items.POTATO;
            default -> Items.BOOK;
        };
    }

    private static void fall(ServerPlayer crawler, ParticleOptions what, Vec3 at) {
        Show.line(crawler.level(), what, at.add(0, THROWN_FROM, 0), at, 0.4, 0.05);
        Show.puff(crawler.level(), what, at, 24, 0.35, 0.1);
    }
}
