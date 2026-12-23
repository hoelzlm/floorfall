package dev.crawlmode.adapter;

import dev.crawlmode.engine.content.ContentReference;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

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
