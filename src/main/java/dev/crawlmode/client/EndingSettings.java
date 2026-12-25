package dev.crawlmode.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class EndingSettings {
    public static final String FILE = "crawlmode-ending-client.toml";
    private static final int FULL = 100;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.IntValue SHAKE = BUILDER
            .comment("How strongly the view shakes when the world ends or a Floor collapses, in percent. 0 keeps it still.",
                    "Minecraft's own setting for Distortion Effects weakens it as well, and Hide Lightning Flashes keeps the light from flickering.")
            .defineInRange("shake", FULL, 0, FULL);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private EndingSettings() {}

    public static double shake() {
        return SHAKE.get() / (double) FULL;
    }
}
