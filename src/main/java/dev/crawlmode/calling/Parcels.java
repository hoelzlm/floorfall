package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Parcels {
    private static final int LOOKS_EVERY = 5;
    private static final int ARMED_AFTER = 10;
    private static final double OPENED_WITHIN = 1.3;
    private static final double WALKS = 1.1;
    private static final int CURIOUS_FOR = 80;
    private static final int BORED_FOR = 160;
    private static final String CURIOUS = "curious_until";
    private static final String BORED = "curious_again_at";
    private static final String BOX = "copper_loot_box";

    private record Parcel(ItemEntity box, long from, long until) {}

    private final Crew crew;
    private final Memory<List<Parcel>> parcels;

    private Parcels(Crew crew) {
        this.crew = crew;
        this.parcels = crew.memory(ArrayList::new);
    }

    static void register(Crew crew) {
        Parcels parcels = new Parcels(crew);
        NeoForge.EVENT_BUS.addListener(parcels::onKill);
        NeoForge.EVENT_BUS.addListener(parcels::onTick);
    }

    private void onKill(LivingDeathEvent event) {
        if (event.getSource().is(Passives.CALLING_DAMAGE)) {
            return;
        }
        Crew.killer(event).ifPresent(crawler -> crew.passive(crawler, Passive.Parcel.class).ifPresent(parcel -> {
            List<Parcel> mine = parcels.of(crawler);
            while (mine.size() >= parcel.most()) {
                mine.removeFirst().box().discard();
            }
            mine.add(leave(crawler.level(), event.getEntity().position(), Clock.ticks(parcel.seconds())));
        }));
    }

    private static Parcel leave(ServerLevel level, Vec3 at, int ticks) {
        ItemStack look = new ItemStack(Items.PAPER);
        look.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, BOX));
        look.set(DataComponents.ITEM_NAME, Component.translatable("item.crawlmode.parcel"));
        ItemEntity box = new ItemEntity(level, at.x, at.y + 0.2, at.z, look, 0, 0.15, 0);
        box.setNeverPickUp();
        box.lifespan = ticks + LOOKS_EVERY;
        level.addFreshEntity(box);
        Show.sound(level, at, SoundEvents.BUNDLE_DROP_CONTENTS, 1, 0.9F);
        return new Parcel(box, level.getGameTime() + ARMED_AFTER, level.getGameTime() + ticks);
    }

    private void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity().tickCount % LOOKS_EVERY != 0) {
            return;
        }
        crew.passive(event.getEntity(), Passive.Parcel.class).ifPresent(parcel -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            List<Parcel> mine = parcels.of(crawler);
            long now = crawler.level().getGameTime();
            for (Parcel left : List.copyOf(mine)) {
                if (left.box().isRemoved() || left.box().level() != crawler.level() || now > left.until()) {
                    left.box().discard();
                    mine.remove(left);
                } else if (now >= left.from() && attract(crawler.level(), left.box(), parcel)) {
                    mine.remove(left);
                    open(crawler, left.box(), parcel);
                }
            }
        });
    }

    private static boolean attract(ServerLevel level, ItemEntity box, Passive.Parcel parcel) {
        Vec3 at = Targets.middle(box);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, at.add(0, 0.5, 0), Math.max(OPENED_WITHIN, parcel.lure()))) {
            if (Targets.distance(monster, at) <= OPENED_WITHIN) {
                return true;
            }
            if (monster instanceof Mob mob && !Monsters.isBoss(mob) && isCurious(mob)) {
                mob.setTarget(null);
                mob.getNavigation().moveTo(box, WALKS);
                Show.puff(level, ParticleTypes.NOTE, mob.getEyePosition().add(0, 0.5, 0), 1, 0.1, 1);
            }
        }
        return false;
    }

    private static boolean isCurious(Mob monster) {
        if (Holds.isDue(monster, BORED)) {
            Holds.rest(monster, CURIOUS, CURIOUS_FOR);
            Holds.rest(monster, BORED, CURIOUS_FOR + BORED_FOR);
        }
        return Holds.isRunning(monster, CURIOUS);
    }

    private static void open(ServerPlayer crawler, ItemEntity box, Passive.Parcel parcel) {
        Vec3 at = Targets.middle(box).add(0, 0.3, 0);
        box.discard();
        List<LivingEntity> near = Targets.monstersInTheOpen(crawler.level(), at, parcel.radius());
        Passives.hurtOthers(crawler, null, at, parcel.radius(), parcel.power());
        near.stream().filter(LivingEntity::isAlive).forEach(monster -> Holds.hold(monster, parcel.sticky()));
        Show.puff(crawler.level(), ParticleTypes.EXPLOSION, at, 2, 0.4, 0);
        Show.puff(crawler.level(), ParticleTypes.POOF, at, 40, 0.5, 0.12);
        Show.sound(crawler.level(), at, SoundEvents.GENERIC_EXPLODE.value(), 1, 1.5F);
    }
}
