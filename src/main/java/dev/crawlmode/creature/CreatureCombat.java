package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.backlot.Limelight;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.magic.Hexes;
import java.io.Reader;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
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

    private static final Supplier<AttachmentType<BossDriver>> BOSS = ATTACHMENTS.register("boss_driver",
            () -> AttachmentType.<BossDriver>builder(holder -> {
                throw new IllegalStateException("a Boss gets its driver when it joins a level");
            }).build());
    static final Supplier<AttachmentType<Lair>> LAIR = ATTACHMENTS.register("lair",
            () -> AttachmentType.builder(() -> new Lair(0, 0, 0, 0)).serialize(Territory.LAIR_CODEC).build());

    static final Supplier<AttachmentType<Scent>> SCENT = ATTACHMENTS.register("hothouse_scent",
            () -> AttachmentType.<Scent>builder(holder -> {
                throw new IllegalStateException("only a spray leaves a scent");
            }).build());

    private CreatureCombat() {}

    public static void register(IEventBus modBus, Supplier<Factions> factions, Supplier<Bosses> bosses, Grounds grounds, BossStaging staging) {
        Hatchery hatchery = new Hatchery(factions);
        ATTACHMENTS.register(modBus);
        GardenHabits.register();
        FinaleHabits.register();
        Footsteps.register(modBus);
        IceRules.register();
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getEntity().entityTags().contains(BossDriver.TAG_DECOY)) {
                event.setCanceled(true);
                return;
            }
            if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof Mob mob) {
                if (mob instanceof CrawlCreature creature) {
                    creature.standOn(grounds);
                    factionLedBy(mob).map(faction -> bosses.get().of(faction)).ifPresent(def ->
                            mob.setData(BOSS, new BossDriver(creature, def, hatchery, staging)));
                }
                List<Ability> abilities = Allegiance.abilitiesOf(mob).stream()
                        .map(id -> factions.get().ability(id)).flatMap(Optional::stream).toList();
                if (!abilities.isEmpty()) {
                    mob.setData(DRIVER, new AbilityDriver(mob, abilities, hatchery));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && mob.isAlive()
                    && !mob.isNoAi() && !Hexes.isHarmless(mob) && !(mob instanceof CrawlCreature creature && creature.isHelpless())) {
                mob.getExistingData(DRIVER).ifPresent(driver -> driver.tick(level));
            }
            if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && mob.isAlive() && !mob.isNoAi()) {
                mob.getExistingData(BOSS).ifPresent(boss -> boss.tick(level));
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
            if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) {
                mob.getExistingData(BOSS).ifPresent(BossDriver::leave);
                mob.getExistingData(DRIVER).ifPresent(driver -> driver.letGo((ServerLevel) mob.level()));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level) {
                mob.getExistingData(DRIVER).ifPresent(driver -> driver.letGo(level));
                hatchery.leaveBehind(level, mob);
                mob.getExistingData(BOSS).ifPresent(boss -> boss.die(level));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent event) -> {
            LivingEntity target = event.getNewAboutToBeSetTarget();
            if (target != null && (Allegiance.sameFaction(event.getEntity(), target)
                    || event.getEntity() instanceof CrawlCreature creature && !creature.mayChase(target.position()))) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            Entity attacker = event.getSource().getEntity();
            if (event.getEntity() instanceof Mob mob && mob.getExistingData(DRIVER).filter(driver -> driver.wardsOff(event.getSource())).isPresent()) {
                mob.playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 0.7F);
                event.setCanceled(true);
            }
            if (attacker != null && attacker != event.getEntity() && Allegiance.sameFaction(attacker, event.getEntity())) {
                event.setCanceled(true);
            }
            if (event.getEntity() instanceof CrawlCreature creature && ArcadeActs.wardsOff(creature, event.getSource())) {
                creature.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 0.8F);
                event.setCanceled(true);
            }
            if (event.getEntity() instanceof CrawlCreature creature && creature.stopsWithItsDoor(event.getSource())) {
                creature.playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 0.7F);
                event.setCanceled(true);
            }
            if (event.getEntity() instanceof Mob mob && mob.getExistingData(BOSS).filter(boss -> boss.shrugsOff(event.getSource())).isPresent()) {
                mob.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.6F, 0.6F);
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getEntity() instanceof Mob mob) {
                mob.getExistingData(DRIVER).ifPresent(driver -> driver.press(event.getInflictedDamage()));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (LivingDamageEvent.Pre event) -> {
            Entity attacker = event.getSource().getEntity();
            if (attacker != null && event.getEntity().level() instanceof ServerLevel level) {
                event.setNewDamage((float) (event.getNewDamage() * Limelight.share(
                        GroundMark.isInTheLimelight(level, attacker), GroundMark.isInTheLimelight(level, event.getEntity()))));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) -> {
            if (event.getEntity() instanceof PerformerCreature performer) {
                event.setNewDamage((float) performer.admit(event.getSource(), event.getNewDamage()));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Pre event) -> {
            if (event.getEntity() instanceof Mob mob) {
                mob.getExistingData(DRIVER).ifPresent(driver -> event.setNewDamage((float) driver.admit(event.getSource(), event.getNewDamage())));
                mob.getExistingData(BOSS).ifPresent(boss -> event.setNewDamage(boss.admit(event.getSource(), event.getNewDamage())));
            }
        });
    }

    static boolean ridesOn(Mob mob, LivingEntity crawler) {
        return mob.getExistingData(DRIVER).filter(driver -> driver.ridesOn(crawler)).isPresent();
    }

    static void shakeOff(Mob mob) {
        mob.getExistingData(DRIVER).ifPresent(AbilityDriver::shake);
    }

    public static boolean hush(Mob mob, int ticks) {
        Optional<AbilityDriver> driver = mob.getExistingData(DRIVER);
        driver.ifPresent(abilities -> abilities.hush(ticks));
        return driver.isPresent();
    }

    public static void showBar(ServerLevel level, Entity entity) {
        entity.getExistingData(BOSS).ifPresent(boss -> boss.showBar(level));
    }

    public static Set<UUID> strikersOf(Mob boss) {
        return boss.getExistingData(BOSS).map(BossDriver::strikers).orElse(Set.of());
    }

    public static Optional<String> factionLedBy(Mob mob) {
        return mob.entityTags().stream().filter(tag -> tag.startsWith(Bosses.MOB_TAG))
                .map(tag -> tag.substring(Bosses.MOB_TAG.length())).findFirst();
    }
}
