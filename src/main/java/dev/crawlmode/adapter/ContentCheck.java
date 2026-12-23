package dev.crawlmode.adapter;

import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.ContentReference;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

final class ContentCheck {
    private ContentCheck() {}

    static void requireKnown(RegistryAccess registries, List<ContentReference> references) {
        List<String> unknown = references.stream()
                .filter(reference -> !isKnown(registries, reference))
                .map(reference -> "unknown " + reference.kind().label() + " '" + reference.id() + "' in " + reference.place())
                .toList();
        if (!unknown.isEmpty()) {
            throw new IllegalStateException("Unknown ids in data files:\n" + String.join("\n", unknown));
        }
    }

    static void requireFittingEnchantments(RegistryAccess registries, LootTables tables) {
        Registry<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        requireNone("the loot tables", Stream.of(LootTier.values())
                .flatMap(tier -> tables.entries(tier).stream().filter(item -> !item.enchants().isEmpty())
                        .flatMap(item -> misfits(enchantments, item).map(misfit -> tier.key() + " " + item.id() + " " + misfit)))
                .toList());
    }

    static void requireFittingEnchantments(RegistryAccess registries, String place, List<LootItem> goods) {
        Registry<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        requireNone(place, goods.stream().filter(item -> !item.enchants().isEmpty())
                .flatMap(item -> misfits(enchantments, item).map(misfit -> item.id() + " " + misfit)).toList());
    }

    private static void requireNone(String place, List<String> misfits) {
        if (!misfits.isEmpty()) {
            throw new IllegalStateException("Enchantments that do not fit in " + place + ":\n" + String.join("\n", misfits));
        }
    }

    private static Stream<String> misfits(Registry<Enchantment> enchantments, LootItem item) {
        ItemStack stack = ItemStacks.of(item.id(), item.count()).orElseThrow();
        List<String> ids = item.enchants().keySet().stream().sorted().toList();
        List<String> found = new ArrayList<>();
        for (String id : ids) {
            Holder<Enchantment> enchantment = holder(enchantments, id);
            int most = enchantment.value().getMaxLevel();
            if (!stack.supportsEnchantment(enchantment)) {
                found.add("cannot carry " + id);
            }
            if (item.enchants().get(id) > most) {
                found.add("has " + id + " " + item.enchants().get(id) + ", the most is " + most);
            }
            ids.stream().filter(other -> other.compareTo(id) > 0)
                    .filter(other -> !Enchantment.areCompatible(enchantment, holder(enchantments, other)))
                    .forEach(other -> found.add("has " + id + " and " + other + ", which exclude each other"));
        }
        return found.stream();
    }

    private static Holder<Enchantment> holder(Registry<Enchantment> enchantments, String id) {
        return enchantments.get(Identifier.parse(id)).orElseThrow();
    }

    private static boolean isKnown(RegistryAccess registries, ContentReference reference) {
        Identifier id = Identifier.tryParse(reference.id());
        return id != null && registries.lookupOrThrow(registryOf(reference.kind())).containsKey(id);
    }

    private static ResourceKey<? extends Registry<?>> registryOf(ContentReference.Kind kind) {
        return switch (kind) {
            case ITEM -> Registries.ITEM;
            case ENTITY -> Registries.ENTITY_TYPE;
            case ENCHANTMENT -> Registries.ENCHANTMENT;
            case EFFECT -> Registries.MOB_EFFECT;
            case PARTICLE -> Registries.PARTICLE_TYPE;
            case SOUND -> Registries.SOUND_EVENT;
        };
    }
}
