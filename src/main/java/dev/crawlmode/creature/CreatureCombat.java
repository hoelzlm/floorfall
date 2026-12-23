package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Factions;
import java.io.Reader;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class CreatureCombat {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private static final Supplier<AttachmentType<AbilityDriver>> DRIVER = ATTACHMENTS.register("ability_driver",
            () -> AttachmentType.builder(holder -> new AbilityDriver((Mob) holder, List.of(), new Hatchery(() -> Factions.load(Reader.nullReader())))).build());

    private CreatureCombat() {}

    public static void register(IEventBus modBus, Supplier<Factions> factions) {
        Hatchery hatchery = new Hatchery(factions);
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof Mob mob) {
                List<Ability> abilities = Allegiance.abilitiesOf(mob).stream()
                        .map(id -> factions.get().ability(id)).flatMap(Optional::stream).toList();
                if (!abilities.isEmpty()) {
                    mob.setData(DRIVER, new AbilityDriver(mob, abilities, hatchery));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && mob.isAlive()
                    && !mob.isNoAi() && !(mob instanceof CrawlCreature creature && creature.isHelpless())) {
                mob.getExistingData(DRIVER).ifPresent(driver -> driver.tick(level));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level) {
                hatchery.leaveBehind(level, mob);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent event) -> {
            if (event.getNewAboutToBeSetTarget() != null
                    && Allegiance.sameFaction(event.getEntity(), event.getNewAboutToBeSetTarget())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            Entity attacker = event.getSource().getEntity();
            if (attacker != null && attacker != event.getEntity() && Allegiance.sameFaction(attacker, event.getEntity())) {
                event.setCanceled(true);
            }
        });
    }
}
