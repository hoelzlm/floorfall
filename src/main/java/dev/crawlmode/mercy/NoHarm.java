package dev.crawlmode.mercy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class NoHarm {
    private static final double SMASH_SHOVES_WITHIN = 4.5;

    private final MayHarm rule;
    private final PlacedHazards hazards;
    private final Map<UUID, Long> refusedABlow = new HashMap<>();
    private final Map<ServerPlayer, Vec3> standing = new HashMap<>();

    private NoHarm(MayHarm rule, PlacedHazards hazards) {
        this.rule = rule;
        this.hazards = hazards;
    }

    public static void register(IEventBus modBus, MayHarm rule) {
        NoHarm noHarm = new NoHarm(rule, new PlacedHazards(modBus));
        NeoForge.EVENT_BUS.addListener(noHarm::refuseHarm);
        NeoForge.EVENT_BUS.addListener(noHarm::refuseHarmfulEffects);
        NeoForge.EVENT_BUS.addListener(noHarm::holdAgainstKnockback);
        NeoForge.EVENT_BUS.addListener(noHarm::holdAgainstExplosions);
        NeoForge.EVENT_BUS.addListener(noHarm::holdAgainstHooks);
        NeoForge.EVENT_BUS.addListener(noHarm::turnAwayLightning);
        NeoForge.EVENT_BUS.addListener(noHarm::noteBystandersOfASmash);
        NeoForge.EVENT_BUS.addListener(noHarm::settleBystanders);
        NeoForge.EVENT_BUS.addListener(noHarm::noteBlocks);
        NeoForge.EVENT_BUS.addListener(noHarm::noteBuckets);
        NeoForge.EVENT_BUS.addListener(noHarm::markLingering);
        NeoForge.EVENT_BUS.addListener(noHarm::noteLightningFire);
    }

    private boolean spares(Optional<UUID> culprit, Entity victim) {
        return victim instanceof ServerPlayer && culprit.filter(by -> !rule.mayHarm(by, victim.getUUID())).isPresent();
    }

    private void refuseHarm(EntityInvulnerabilityCheckEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) {
            return;
        }
        DamageSource source = event.getSource();
        Optional<UUID> culprit = Culprits.behind(source.getEntity()).or(() -> Culprits.behind(source.getDirectEntity()));
        boolean byABlock = culprit.isEmpty() && source.getEntity() == null;
        if (byABlock) {
            culprit = hazards.touching(victim, source).filter(by -> !rule.mayHarm(by, victim.getUUID())).findFirst();
        }
        if (spares(culprit, victim)) {
            event.setInvulnerable(true);
            if (byABlock && (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.LAVA))) {
                victim.clearFire();
            }
            if (source.getDirectEntity() instanceof ServerPlayer) {
                refusedABlow.put(victim.getUUID(), victim.level().getGameTime());
            }
        }
    }

    private void refuseHarmfulEffects(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && spares(Culprits.behind(event.getEffectSource()), event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private void holdAgainstKnockback(LivingKnockBackEvent event) {
        Long refused = refusedABlow.get(event.getEntity().getUUID());
        if (refused != null && refused == event.getEntity().level().getGameTime()) {
            event.setCanceled(true);
        }
    }

    private void holdAgainstExplosions(ExplosionKnockbackEvent event) {
        Optional<UUID> culprit = Culprits.behind(event.getExplosion().getIndirectSourceEntity())
                .or(() -> Culprits.behind(event.getExplosion().getDirectSourceEntity()));
        if (spares(culprit, event.getAffectedEntity())) {
            event.setKnockbackVelocity(Vec3.ZERO);
        }
    }

    private void holdAgainstHooks(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof FishingHook hook && event.getRayTraceResult() instanceof EntityHitResult hit
                && spares(Culprits.behind(hook), hit.getEntity())) {
            event.setCanceled(true);
        }
    }

    private void turnAwayLightning(EntityStruckByLightningEvent event) {
        if (spares(Culprits.behind(event.getLightning()), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private void noteBystandersOfASmash(LivingDamageEvent.Post event) {
        if (event.getSource().is(DamageTypes.MACE_SMASH) && event.getSource().getEntity() instanceof ServerPlayer smasher) {
            event.getEntity().level().getEntitiesOfClass(ServerPlayer.class,
                            event.getEntity().getBoundingBox().inflate(SMASH_SHOVES_WITHIN),
                            bystander -> bystander != smasher && spares(Optional.of(smasher.getUUID()), bystander))
                    .forEach(bystander -> standing.putIfAbsent(bystander, bystander.getDeltaMovement()));
        }
    }

    private void settleBystanders(ServerTickEvent.Post event) {
        standing.forEach((bystander, movement) -> {
            bystander.setDeltaMovement(movement);
            bystander.syncVelocity = true;
        });
        standing.clear();
    }

    private void noteBlocks(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer crawler && event.getLevel() instanceof ServerLevel level) {
            List<BlockPos> placed = new ArrayList<>();
            if (event instanceof BlockEvent.EntityMultiPlaceEvent several) {
                several.getReplacedBlockSnapshots().forEach(before -> placed.add(before.getPos()));
            } else {
                placed.add(event.getPos());
            }
            placed.forEach(at -> hazards.remember(level, at, crawler.getUUID(),
                    level.getBlockState(at).getBlock() instanceof BaseFireBlock));
        }
    }

    private void noteBuckets(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer crawler && event.getItemStack().getItem() instanceof BucketItem bucket
                && bucket.getContent() != Fluids.EMPTY)) {
            return;
        }
        ServerLevel level = crawler.level();
        Vec3 eyes = crawler.getEyePosition();
        BlockHitResult aimed = level.clip(new ClipContext(eyes,
                eyes.add(crawler.getLookAngle().scale(crawler.blockInteractionRange())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, crawler));
        if (aimed.getType() == HitResult.Type.BLOCK) {
            Stream.of(aimed.getBlockPos(), aimed.getBlockPos().relative(aimed.getDirection()))
                    .filter(at -> !level.getFluidState(at).isSource() && !level.getFluidState(at).is(FluidTags.WATER))
                    .forEach(at -> hazards.remember(level, at, crawler.getUUID(), false));
        }
    }

    private void markLingering(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide() || event.loadedFromDisk()
                || !(entity instanceof PrimedTnt || entity instanceof FallingBlockEntity || entity instanceof AreaEffectCloud)) {
            return;
        }
        Culprits.behind(entity).or(() -> hazards.placerOf(event.getLevel(), entity.blockPosition()))
                .ifPresent(crawler -> Culprits.mark(entity, crawler));
    }

    private void noteLightningFire(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LightningBolt bolt && bolt.level() instanceof ServerLevel level) {
            Culprits.behind(bolt).ifPresent(crawler -> hazards.remember(level, bolt.blockPosition(), crawler, true));
        }
    }
}
