package dev.crawlmode.calling;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.magic.Hexes;
import dev.crawlmode.magic.Spells;
import dev.crawlmode.npc.NpcTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class Employer {
    private static final int COLOUR = 0x7F9F4A;

    private final Crew crew;

    private Employer(Crew crew) {
        this.crew = crew;
    }

    static void register(Crew crew) {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, new Employer(crew)::onBlow);
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).filter(ServerPlayer::isShiftKeyDown).ifPresent(crawler ->
                crew.passive(crawler, Passive.Hire.class).ifPresent(hire -> {
                    if (event.getEntity() instanceof Mob worker && worker.isAlive() && !Monsters.isBoss(worker) && !Hexes.isTurned(worker)
                            && hire.isDesperate(worker.getHealth() / worker.getMaxHealth()) && pay(crawler, hire.coins())) {
                        event.setCanceled(true);
                        sign(crawler, worker, hire);
                    }
                }));
    }

    private static boolean pay(ServerPlayer crawler, int coins) {
        if (crawler.getInventory().countItem(NpcTypes.COIN.get()) < coins) {
            Passives.tell(crawler, "message.crawlmode.calling.no_coins", ChatFormatting.RED);
            return false;
        }
        if (coins > 0) {
            crawler.getInventory().clearOrCountMatchingItems(stack -> stack.is(NpcTypes.COIN.get()), false, coins,
                    crawler.inventoryMenu.getCraftSlots());
        }
        return true;
    }

    private static void sign(ServerPlayer crawler, Mob worker, Passive.Hire hire) {
        if (hire.promoted()) {
            worker.setHealth(worker.getMaxHealth());
        }
        Spells.hire(crawler, worker, COLOUR, Clock.ticks(hire.seconds()), hire.most());
        Show.puff(crawler.level(), ParticleTypes.HAPPY_VILLAGER, Targets.middle(worker), 16, 0.4, 0.1);
        Show.sound(crawler, SoundEvents.VILLAGER_TRADE, 1.2F, 0.8F);
        Passives.tell(crawler, "message.crawlmode.calling.hired", ChatFormatting.GREEN);
    }
}
