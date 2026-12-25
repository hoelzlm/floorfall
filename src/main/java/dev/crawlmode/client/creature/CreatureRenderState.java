package dev.crawlmode.client.creature;

import dev.crawlmode.creature.BossLook;
import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

public class CreatureRenderState extends LivingEntityRenderState {
    public float swing;
    public @Nullable AbilityKind act;
    public boolean windingUp;
    public float actProgress;
    public boolean airborne;
    public float opacity = 1;
    public float depth;
    public float lying;
    public float closed;
    public boolean inIce;
    public boolean inThickIce;
    public boolean boss;
    public float collapse;
    public BossLook look = BossLook.NONE;
    public float moodTicks;

    public float windup(AbilityKind... kinds) {
        if (windingUp) {
            for (AbilityKind kind : kinds) {
                if (kind == act) {
                    return 1 - (1 - actProgress) * (1 - actProgress);
                }
            }
        }
        return 0;
    }

    public boolean striking(AbilityKind kind) {
        return !windingUp && act == kind;
    }
}
