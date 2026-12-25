package dev.crawlmode.creature;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class FinaleProp extends Entity {
    public static final String SPARK = "spark";
    interface Part {
        boolean play(ServerLevel level, FinaleProp prop);
    }

    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(FinaleProp.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(FinaleProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FLAT = SynchedEntityData.defineId(FinaleProp.class, EntityDataSerializers.BOOLEAN);

    private Part part;

    public FinaleProp(EntityType<? extends FinaleProp> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static FinaleProp bring(ServerLevel level, String look, double size, Vec3 at, Part part) {
        FinaleProp prop = new FinaleProp(CreatureTypes.FINALE_PROP.get(), level);
        prop.part = part;
        prop.look(look);
        prop.getEntityData().set(SIZE, (float) size);
        prop.setPos(at);
        level.addFreshEntity(prop);
        return prop;
    }

    FinaleProp spinning() {
        getEntityData().set(FLAT, true);
        return this;
    }

    void look(String look) {
        getEntityData().set(LOOK, look);
    }

    Part part() {
        return part;
    }

    public String look() {
        return getEntityData().get(LOOK);
    }

    public float size() {
        return getEntityData().get(SIZE);
    }

    public boolean isFlat() {
        return getEntityData().get(FLAT);
    }

    static Vec3 above(Entity head) {
        return head.position().add(0, head.getBbHeight() + 0.55, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, "");
        builder.define(SIZE, 1F);
        builder.define(FLAT, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && (part == null || !part.play(level, this))) {
            discard();
        }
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
