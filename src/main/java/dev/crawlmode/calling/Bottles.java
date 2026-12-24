package dev.crawlmode.calling;

import dev.crawlmode.arms.Arms;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.calling.Passive;
import java.util.Comparator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Bottles {
    private static final int THROWN_EVERY = 10;
    private static final ParticleOptions GLASS = new ItemParticleOption(ParticleTypes.ITEM, Items.GLASS_BOTTLE);

    private static final class Shelf {
        private int bottles;
    }

    private final Crew crew;
    private final Memory<Shelf> shelves;

    private Bottles(Crew crew) {
        this.crew = crew;
        this.shelves = crew.memory(Shelf::new);
    }

    static void register(Crew crew) {
        Bottles bottles = new Bottles(crew);
        NeoForge.EVENT_BUS.addListener(bottles::onDrink);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, bottles::onBlow);
        NeoForge.EVENT_BUS.addListener(bottles::onTick);
    }

    static boolean isPotion(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return Arms.isDraught(stack) || contents != null && contents.hasEffects();
    }

    private void onDrink(LivingEntityUseItemEvent.Finish event) {
        if (isPotion(event.getItem())) {
            crew.passive(event.getEntity(), Passive.Bottles.class).ifPresent(bottles -> {
                shelves.of(event.getEntity()).bottles = bottles.count();
                Passives.tell((ServerPlayer) event.getEntity(), "message.crawlmode.calling.bottles", ChatFormatting.GREEN);
            });
        }
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).ifPresent(crawler -> crew.passive(crawler, Passive.Bottles.class).ifPresent(bottles -> {
            Shelf shelf = shelves.of(crawler);
            if (shelf.bottles > 0) {
                shelf.bottles--;
                event.setAmount((float) (event.getAmount() + bottles.power()));
                smash(crawler, event.getEntity(), bottles);
            }
        }));
    }

    private void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity().tickCount % THROWN_EVERY != 0) {
            return;
        }
        crew.passive(event.getEntity(), Passive.Bottles.class).filter(bottles -> bottles.flies() > 0).ifPresent(bottles -> {
            ServerPlayer crawler = (ServerPlayer) event.getEntity();
            Shelf shelf = shelves.of(crawler);
            if (shelf.bottles > 0) {
                Targets.monstersInTheOpen(crawler.level(), crawler.getEyePosition(), bottles.flies()).stream()
                        .min(Comparator.comparingDouble(crawler::distanceToSqr)).ifPresent(monster -> {
                            shelf.bottles--;
                            Show.line(crawler.level(), GLASS, crawler.getEyePosition(), Targets.middle(monster));
                            monster.hurtServer(crawler.level(), Passives.harm(crawler.level(), crawler), (float) bottles.power());
                            smash(crawler, monster, bottles);
                        });
            }
        });
    }

    private static void smash(ServerPlayer crawler, LivingEntity monster, Passive.Bottles bottles) {
        Holds.hold(monster, bottles.stun());
        Show.puff(crawler.level(), GLASS, monster.getEyePosition(), 24, 0.25, 0.15);
        Show.sound(crawler.level(), monster.position(), SoundEvents.GLASS_BREAK, 1.2F, 1);
        if (bottles.shards() > 0) {
            Passives.hurtOthers(crawler, monster, Targets.middle(monster), bottles.shards(), bottles.power());
        }
    }
}
