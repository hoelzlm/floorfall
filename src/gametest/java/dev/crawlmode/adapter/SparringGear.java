package dev.crawlmode.adapter;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.calling.Calling;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.GearSlot;
import dev.crawlmode.engine.faction.OptionLine;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.Progression;
import dev.crawlmode.engine.progression.Stat;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

record SparringGear(String name, int level, Map<GearSlot, String> items, List<Worn> enchantments, Optional<Calling> calling) {
    record Worn(GearSlot slot, String enchantment, int level) {}

    static final SparringGear BARE_HANDS = new SparringGear("BARE_HANDS", 1, Map.of(), List.of(), Optional.empty());
    private static final Map<Stat, Double> POINTS = Map.of(Stat.MIGHT, 0.35, Stat.VIGOR, 0.35, Stat.AGILITY, 0.15);

    static SparringGear arriving(FloorSpec spec) {
        return read(spec, "arriving");
    }

    static SparringGear later(FloorSpec spec) {
        return read(spec, "later");
    }

    static SparringGear full(FloorSpec spec) {
        return read(spec, "full");
    }

    private static SparringGear read(FloorSpec spec, String when) {
        List<SparringGear> found = new ArrayList<>();
        DataFile.of("gear.txt of Floor " + spec.floor(), new InputStreamReader(Objects.requireNonNull(SparringGear.class
                .getResourceAsStream("/data/crawlmode/floors/" + spec.floor() + "/gear.txt")), StandardCharsets.UTF_8)).forEachLine(text -> {
                    OptionLine line = OptionLine.parse(text);
                    if (line.tokens().getFirst().equals(when)) {
                        found.add(parse("FLOOR_" + spec.floor() + "_" + when.toUpperCase(Locale.ROOT), line.optionsFrom(1)));
                    }
                });
        return found.getFirst();
    }

    private static SparringGear parse(String name, OptionLine.Options options) {
        Map<GearSlot, String> items = new EnumMap<>(GearSlot.class);
        for (GearSlot slot : GearSlot.values()) {
            if (options.has(slot.key())) {
                items.put(slot, options.id(slot.key()));
            }
        }
        List<Worn> enchantments = options.all("enchant").stream().map(SparringGear::worn).toList();
        return new SparringGear(name, options.count("level"), items, enchantments,
                options.has("calling") ? CallingAdapter.rules().find(options.text("calling")) : Optional.empty());
    }

    private static Worn worn(String text) {
        int first = text.indexOf(':');
        int last = text.lastIndexOf(':');
        GearSlot slot = Stream.of(GearSlot.values()).filter(known -> known.key().equals(text.substring(0, first))).findFirst().orElseThrow();
        return new Worn(slot, text.substring(first + 1, last), Integer.parseInt(text.substring(last + 1)));
    }

    void equip(GameTestHelper helper, ServerPlayer crawler) {
        for (GearSlot slot : GearSlot.values()) {
            ItemStack stack = items.containsKey(slot)
                    ? new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(items.get(slot)))) : ItemStack.EMPTY;
            for (Worn worn : enchantments) {
                if (worn.slot() == slot) {
                    stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                            .getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(worn.enchantment()))), worn.level());
                }
            }
            crawler.setItemSlot(EquipmentSlot.byName(slot.key()), stack);
        }
        ProgressionAdapter.show(crawler.level().getServer(), training(crawler));
    }

    Effect.ShowCharacterSheet training(ServerPlayer crawler) {
        return new Effect.ShowCharacterSheet(crawler.getUUID(), sheet(crawler));
    }

    @Override
    public String toString() {
        return name;
    }

    private CharacterSheet sheet(ServerPlayer crawler) {
        Progression progression = new Progression(ProgressionAdapter.loadRules());
        progression.begin(crawler.getUUID());
        progression.raiseTo(crawler.getUUID(), level);
        int points = progression.sheet(crawler.getUUID()).orElseThrow().unspentPoints();
        POINTS.forEach((stat, share) -> {
            for (int point = 0; point < Math.round(points * share); point++) {
                progression.spendPoints(crawler.getUUID(), stat.key(), 1);
            }
        });
        calling.ifPresent(chosen -> progression.boost(crawler.getUUID(), chosen.stats(), Map.of()));
        return progression.sheet(crawler.getUUID()).orElseThrow();
    }
}
