package dev.crawlmode.client.ending;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.ending.Loop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

final class EndingSounds {
    private static final SoundEvent RUMBLE = sound("rumble");
    private static final SoundEvent JOLT = sound("jolt");
    private static final SoundEvent CRACK = sound("crack");
    private static final SoundEvent BREAKING = sound("breaking");
    private static final SoundEvent IMPACT = sound("impact");
    private static final SoundEvent FALL = sound("fall");
    private static final SoundEvent LANDING = sound("landing");
    private static final int IMPACTS_APART = 3;

    private static final class Rumble extends AbstractTickableSoundInstance {
        private float wanted;

        private Rumble() {
            super(RUMBLE, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.01F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume += (wanted - volume) * 0.2F;
            pitch = 0.8F + 0.35F * volume;
            if (wanted <= 0 && volume < 0.01F) {
                stop();
            }
        }
    }

    private final Loop loop = new Loop();
    private Rumble rumble;
    private int quietFor;

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "ending." + name));
    }

    void rumble(double strength) {
        quietFor = Math.max(0, quietFor - 1);
        SoundManager player = Minecraft.getInstance().getSoundManager();
        if (loop.startsNow(strength, rumble != null && player.isActive(rumble))) {
            rumble = new Rumble();
            player.play(rumble);
        }
        if (rumble != null) {
            rumble.wanted = (float) strength;
        }
    }

    void jolt(double strength) {
        everywhere(JOLT, (float) (0.35 + 0.65 * strength), 1.1F - 0.3F * (float) strength);
    }

    void fall() {
        everywhere(FALL, 1, 1);
    }

    void landing() {
        everywhere(LANDING, 0.9F, 1);
    }

    void crack(BlockPos at, RandomSource random) {
        at(CRACK, at, 0.8F, 0.7F + 0.4F * random.nextFloat());
    }

    void breaking(BlockPos at, RandomSource random) {
        at(BREAKING, at, 2, 0.8F + 0.3F * random.nextFloat());
    }

    void impact(BlockPos at, RandomSource random) {
        if (quietFor == 0) {
            quietFor = IMPACTS_APART;
            at(IMPACT, at, 1.2F, 0.7F + 0.4F * random.nextFloat());
        }
    }

    private static void at(SoundEvent sound, BlockPos at, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.BLOCKS, volume, pitch, SoundInstance.createUnseededRandom(), at));
    }

    private static void everywhere(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.location(), SoundSource.AMBIENT, volume, pitch,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }
}
