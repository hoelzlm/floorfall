package dev.crawlmode.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PartySettings {
    public static final String FILE = "crawlmode-party-client.toml";

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue LIST_ON_HUD = BUILDER
            .comment("Show the members of your Party on the HUD")
            .define("listOnHud", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private PartySettings() {}
}
