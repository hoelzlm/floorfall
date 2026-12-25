package dev.crawlmode.lootbox;

import dev.crawlmode.engine.LootTier;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LootBoxShow extends Entity {
    public static final int BURST_AT = 14;
    public static final int VANISHING_TICKS = 8;
    private static final int LID_OPENS_BEFORE_A_PRIZE = 8;
    private static final int BURST_LASTS = 70;
    private static final int STAYS_AFTER_THE_LAST_PRIZE = 34;
    private static final int LONGEST = 600;
    private static final int RATTLE_EVERY = 4;
    private static final int RAIN_EVERY = 5;
    private static final int WAIL_EVERY = 7;
    private static final float[] WAIL = {1, 0.94F, 0.89F, 0.6F};
    private static final double NEARBY = 12;
    private static final double[] DISTANCES = {2.7, 2.2, 1.7, 1.3, 1};
    private static final double[] STEPS_UP = {0, 0.5, 1};
    private static final int[] CONFETTI = {0xFF4F9A, 0xFFD23F, 0x4DFF88, 0x4DB8FF, 0xB36BFF, 0xFF9A3D};

    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(LootBoxShow.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LOST = SynchedEntityData.defineId(LootBoxShow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(LootBoxShow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> VANISHING =
            SynchedEntityData.defineId(LootBoxShow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> PRIZE =
            SynchedEntityData.defineId(LootBoxShow.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> PRIZES_SHOWN =
            SynchedEntityData.defineId(LootBoxShow.class, EntityDataSerializers.INT);

    private UUID crawler;
    private int opensAt;
    private int endsAt = LONGEST;
    private int openSince;
    private int prizeSince;
    private int vanishingSince;
    private ItemStack prizeBefore = ItemStack.EMPTY;
    private ItemStack prizeNow = ItemStack.EMPTY;

    LootBoxShow(EntityType<LootBoxShow> type, Level level) {
        super(type, level);
    }

    public static void open(ServerPlayer crawler, LootTier tier, int ticksToFirstPrize) {
        begin(crawler, tier, false).opensAt = ticksToFirstPrize - LID_OPENS_BEFORE_A_PRIZE;
    }

    public static void burst(ServerPlayer crawler, LootTier tier) {
        begin(crawler, tier, true).endsAt = BURST_LASTS;
    }

    private static LootBoxShow begin(ServerPlayer crawler, LootTier tier, boolean lost) {
        ServerLevel level = crawler.level();
        LootBoxShow show = new LootBoxShow(LootBoxShows.TYPE.get(), level);
        show.crawler = crawler.getUUID();
        show.getEntityData().set(TIER, tier.ordinal());
        show.getEntityData().set(LOST, lost);
        show.setPos(place(crawler));
        show.setYRot(crawler.getYRot() + 180);
        level.addFreshEntity(show);
        return show;
    }

    private static Vec3 place(ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        for (double distance : DISTANCES) {
            for (double up : STEPS_UP) {
                Vec3 at = crawler.position().add(ahead.scale(distance)).add(0, up, 0);
                if (crawler.level().noCollision(AABB.ofSize(at.add(0, LootBoxShows.HEIGHT / 2 + 0.01, 0), LootBoxShows.WIDTH,
                        LootBoxShows.HEIGHT, LootBoxShows.WIDTH))) {
                    return at;
                }
            }
        }
        return crawler.position().add(ahead.scale(DISTANCES[DISTANCES.length - 1]));
    }

    public static Optional<LootBoxShow> of(ServerPlayer crawler) {
        return crawler.level().getEntitiesOfClass(LootBoxShow.class, crawler.getBoundingBox().inflate(NEARBY),
                show -> crawler.getUUID().equals(show.crawler) && !show.isLost()).stream().findFirst();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TIER, 0);
        builder.define(LOST, false);
        builder.define(OPEN, false);
        builder.define(VANISHING, false);
        builder.define(PRIZE, ItemStack.EMPTY);
        builder.define(PRIZES_SHOWN, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (data.equals(OPEN)) {
            openSince = tickCount;
        } else if (data.equals(VANISHING)) {
            vanishingSince = tickCount;
        } else if (data.equals(PRIZES_SHOWN)) {
            prizeBefore = prizeNow;
            prizeNow = getEntityData().get(PRIZE);
            prizeSince = tickCount;
        }
    }

    public LootTier tier() {
        return LootTier.values()[getEntityData().get(TIER)];
    }

    public boolean isLost() {
        return getEntityData().get(LOST);
    }

    public boolean isOpen() {
        return getEntityData().get(OPEN);
    }

    public boolean isVanishing() {
        return getEntityData().get(VANISHING);
    }

    public int openSince() {
        return openSince;
    }

    public int vanishingSince() {
        return vanishingSince;
    }

    public int prizeSince() {
        return prizeSince;
    }

    public ItemStack prize() {
        return prizeNow;
    }

    public ItemStack prizeBefore() {
        return prizeBefore;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getPlayerByUUID(crawler) == null || tickCount >= endsAt + VANISHING_TICKS) {
            discard();
        } else if (tickCount == endsAt) {
            getEntityData().set(VANISHING, true);
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 12, 0.25, 0.2, 0.25, 0.03);
        } else if (isLost()) {
            wail(level);
        } else if (isOpen()) {
            rain(level);
        } else {
            rattle(level);
        }
    }

    private void rattle(ServerLevel level) {
        if (tickCount >= opensAt) {
            liftLid(level);
        } else if (tickCount == RATTLE_EVERY) {
            sound(SoundEvents.WOOD_FALL, 1, 0.8F);
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.05, getZ(), 10, 0.3, 0.02, 0.3, 0.03);
        } else if (tickCount % RATTLE_EVERY == 0) {
            sound(SoundEvents.NOTE_BLOCK_SNARE.value(), 0.8F, 0.7F + 0.05F * tickCount);
        }
    }

    private void liftLid(ServerLevel level) {
        getEntityData().set(OPEN, true);
        int rank = tier().ordinal();
        sound(SoundEvents.CHEST_OPEN, 1, 1.2F);
        sound(tier().compareTo(LootTier.GOLD) >= 0 ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.FIREWORK_ROCKET_BLAST, 1, 1);
        if (tier().compareTo(LootTier.RADIANT) >= 0) {
            sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
        }
        level.sendParticles(dust(tier().colour(), 1.3F), getX(), mouth(), getZ(), 25 + 12 * rank, 0.35, 0.35, 0.35, 0);
        level.sendParticles(ParticleTypes.FIREWORK, getX(), mouth(), getZ(), 8 + 9 * rank, 0.1, 0.1, 0.1, 0.09 + 0.015 * rank);
        if (tier() == LootTier.JACKPOT) {
            for (int colour : CONFETTI) {
                level.sendParticles(dust(colour, 1.1F), getX(), mouth() + 0.7, getZ(), 14, 0.9, 0.6, 0.9, 0);
            }
        }
    }

    private void rain(ServerLevel level) {
        if (tickCount % RAIN_EVERY == 0) {
            int colour = tier() == LootTier.JACKPOT ? CONFETTI[random.nextInt(CONFETTI.length)] : tier().colour();
            level.sendParticles(dust(colour, 0.8F), getX(), mouth() + 0.4, getZ(), 2 + tier().ordinal(), 0.45, 0.45, 0.45, 0);
        }
    }

    private void wail(ServerLevel level) {
        if (tickCount == BURST_AT) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.7F);
            sound(SoundEvents.ITEM_BREAK.value(), 1, 0.6F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.4, getZ(), 9, 0.25, 0.25, 0.25, 0.04);
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 9, 0.3, 0.2, 0.3, 0.08);
            level.sendParticles(dust(0x55555C, 1.5F), getX(), getY() + 0.6, getZ(), 16, 0.5, 0.4, 0.5, 0);
        } else if (tickCount < BURST_AT && tickCount % RATTLE_EVERY == 0) {
            sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.7F, 0.8F + 0.06F * tickCount);
        } else if (tickCount > BURST_AT) {
            int note = (tickCount - BURST_AT) / WAIL_EVERY - 1;
            if ((tickCount - BURST_AT) % WAIL_EVERY == 0 && note < WAIL.length) {
                sound(SoundEvents.NOTE_BLOCK_TRUMPET.value(), 1, WAIL[note]);
            }
            if (tickCount % RAIN_EVERY == 0) {
                level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 3, 0.2, 0.05, 0.2, 0.01);
            }
        }
    }

    public void reveal(ItemStack prize, boolean last) {
        int shown = getEntityData().get(PRIZES_SHOWN) + 1;
        getEntityData().set(PRIZE, prize.copy());
        getEntityData().set(PRIZES_SHOWN, shown);
        sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1, Math.min(2, 0.8F + 0.15F * shown));
        sound(SoundEvents.ITEM_PICKUP, 0.6F, 0.8F + 0.1F * shown);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FIREWORK, getX(), mouth() + 0.4, getZ(), 5, 0.1, 0.1, 0.1, 0.07);
        }
        if (last) {
            sound(SoundEvents.PLAYER_LEVELUP, 0.7F, 1.2F);
            close(STAYS_AFTER_THE_LAST_PRIZE);
        }
    }

    public void hurry() {
        sound(SoundEvents.CHEST_CLOSE, 1, 1.3F);
        close(1);
    }

    private void close(int ticks) {
        endsAt = tickCount + ticks;
    }

    private double mouth() {
        return getY() + 0.7;
    }

    private static ParticleOptions dust(int colour, float size) {
        return new DustParticleOptions(colour, size);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
