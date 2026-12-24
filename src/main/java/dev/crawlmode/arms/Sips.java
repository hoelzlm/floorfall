package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Sip;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class Sips {
    private static final Sip.Courage COURAGE = Arms.ARSENAL.sip(Sip.Courage.class);
    private static final Sip.Shrink SHRINK = Arms.ARSENAL.sip(Sip.Shrink.class);
    private static final Sip.Breath BREATH = Arms.ARSENAL.sip(Sip.Breath.class);
    private static final Sip.Statue STATUE = Arms.ARSENAL.sip(Sip.Statue.class);
    private static final Sip.Rush RUSH = Arms.ARSENAL.sip(Sip.Rush.class);
    private static final Sip.Climb CLIMB = Arms.ARSENAL.sip(Sip.Climb.class);
    private static final float BURNS_FOR = 2;
    private static final int CRASH_LEVEL = 1;
    private static final double AT_THE_WALL = 0.1;
    private static final int FLAMES = 4;

    public static final DeferredHolder<MobEffect, MobEffect> COURAGEOUS = lasting("courageous", 0xD98E3A);
    public static final DeferredHolder<MobEffect, MobEffect> SHRUNK = Arms.EFFECTS.register("shrunk", () -> changing(0x8FD3E8,
            "shrunk", new Change(Attributes.SCALE, SHRINK.size() / 100 - 1), new Change(Attributes.MOVEMENT_SPEED, SHRINK.faster() / 100)));
    public static final DeferredHolder<MobEffect, MobEffect> BREATHING_FIRE = lasting("breathing_fire", 0xE8501E);
    public static final DeferredHolder<MobEffect, MobEffect> PETRIFIED = Arms.EFFECTS.register("petrified", () -> changing(0x94928C,
            "petrified", new Change(Attributes.MOVEMENT_SPEED, -1), new Change(Attributes.JUMP_STRENGTH, -1))
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Arms.id("petrified"), 1, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> RUSHING = Arms.EFFECTS.register("rushing", () -> changing(0x6B3E26,
            "rushing", new Change(Attributes.ATTACK_SPEED, RUSH.swings() / 100), new Change(Attributes.MOVEMENT_SPEED, RUSH.steps() / 100)));
    public static final DeferredHolder<MobEffect, MobEffect> CLIMBING = lasting("climbing", 0x7DA35A);

    private record Change(Holder<Attribute> attribute, double by) {}

    private Sips() {}

    private static DeferredHolder<MobEffect, MobEffect> lasting(String name, int colour) {
        return Arms.EFFECTS.register(name, () -> new Arms.PlainEffect(MobEffectCategory.BENEFICIAL, colour));
    }

    private static MobEffect changing(int colour, String name, Change... changes) {
        MobEffect effect = new Arms.PlainEffect(MobEffectCategory.BENEFICIAL, colour);
        for (Change change : changes) {
            effect.addAttributeModifier(change.attribute(), Arms.id(name), change.by(), Operation.ADD_MULTIPLIED_TOTAL);
        }
        return effect;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(Sips::onDamage);
        NeoForge.EVENT_BUS.addListener(Sips::onExpired);
        NeoForge.EVENT_BUS.addListener(Sips::onTick);
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> holdStill(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem event) -> holdStill(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> holdStill(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> holdStill(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock event) -> holdStill(event.getEntity(), event));
    }

    public static boolean isStatue(Player player) {
        return player.hasEffect(PETRIFIED);
    }

    private static void holdStill(Player player, ICancellableEvent event) {
        if (isStatue(player)) {
            event.setCanceled(true);
        }
    }

    static void begin(ServerPlayer crawler, Sip.Lasting sip) {
        Holder<MobEffect> effect = switch (sip) {
            case Sip.Courage ignored -> COURAGEOUS;
            case Sip.Shrink ignored -> SHRUNK;
            case Sip.Breath ignored -> BREATHING_FIRE;
            case Sip.Statue ignored -> PETRIFIED;
            case Sip.Rush ignored -> RUSHING;
            case Sip.Climb ignored -> CLIMBING;
        };
        crawler.addEffect(new MobEffectInstance(effect, Clock.ticks(sip.seconds()), 0, false, false, true));
        if (sip instanceof Sip.Statue) {
            Show.sound(crawler, SoundEvents.STONE_PLACE, 1.0F, 0.6F);
        }
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer crawler && crawler.hasEffect(COURAGEOUS)
                && Monsters.isMonster(event.getEntity())) {
            int crowd = Targets.monstersInTheOpen(crawler.level(), Targets.middle(crawler), COURAGE.reach()).size();
            event.setAmount((float) (event.getAmount() * COURAGE.times(crowd)));
        }
        if (event.getEntity() instanceof ServerPlayer crawler && isStatue(crawler)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount((float) STATUE.taken(event.getAmount()));
            Show.puff(crawler.level(), ParticleTypes.CRIT, Targets.middle(crawler), 6, 0.3, 0.1);
            Show.sound(crawler, SoundEvents.STONE_HIT, 1.0F, 0.8F);
        }
    }

    private static void onExpired(MobEffectEvent.Expired event) {
        if (event.getEntity() instanceof ServerPlayer crawler && event.getEffectInstance().is(RUSHING)) {
            MinecraftServer server = crawler.level().getServer();
            server.schedule(new TickTask(server.getTickCount(), () -> {
                crawler.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Clock.ticks(RUSH.crash()), CRASH_LEVEL));
                crawler.sendOverlayMessage(Component.translatable("message.crawlmode.coffee_crash"));
            }));
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.hasEffect(CLIMBING) && !player.isSpectator()) {
            climb(player);
        }
        if (player instanceof ServerPlayer crawler && crawler.hasEffect(BREATHING_FIRE) && !crawler.isSpectator()) {
            breathe(crawler, crawler.level());
        }
    }

    private static void climb(Player player) {
        if (player.horizontalCollision) {
            Vec3 speed = player.getDeltaMovement();
            player.setDeltaMovement(speed.x, player.isShiftKeyDown() ? 0 : CLIMB.speed(), speed.z);
        }
        if (!player.level().noCollision(player, player.getBoundingBox().inflate(AT_THE_WALL, 0, AT_THE_WALL))) {
            player.resetFallDistance();
        }
    }

    private static void breathe(ServerPlayer crawler, ServerLevel level) {
        Vec3 look = crawler.getLookAngle();
        Vec3 mouth = crawler.getEyePosition().add(look.scale(0.5)).subtract(0, 0.2, 0);
        for (int i = 0; i < FLAMES; i++) {
            Vec3 stray = new Vec3(crawler.getRandom().nextGaussian(), crawler.getRandom().nextGaussian(), crawler.getRandom().nextGaussian());
            Show.drift(level, ParticleTypes.FLAME, mouth, look.scale(0.45).add(stray.scale(0.06)));
        }
        if (crawler.tickCount % Clock.ticks(BREATH.every()) != 0) {
            return;
        }
        for (LivingEntity monster : Targets.monstersAhead(crawler, level, BREATH.reach())) {
            if (monster.hurtServer(level, level.damageSources().source(Arms.BREATH_DAMAGE, crawler), (float) BREATH.power())) {
                monster.igniteForSeconds(BURNS_FOR);
            }
        }
        Show.sound(crawler, SoundEvents.FIRE_AMBIENT, 0.8F, 1.4F);
    }
}
