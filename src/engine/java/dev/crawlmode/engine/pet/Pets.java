package dev.crawlmode.engine.pet;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;

public final class Pets implements Saved<Pets.Snapshot> {
    private static final long WELL = -1;

    private record SavedPet(long restsUntil) {}

    public record Snapshot(Map<UUID, SavedPet> byCrawler) {
        public static final Snapshot NONE = new Snapshot(Map.of());

        public Snapshot {
            byCrawler = Map.copyOf(byCrawler);
        }
    }

    private static final class Pet {
        private long restsUntil = WELL;
        private PetState shown;
    }

    private final PetRules rules;
    private final Map<UUID, Pet> byCrawler = new LinkedHashMap<>();
    private final Set<UUID> dismissed = new HashSet<>();
    private final List<Effect> pending = new ArrayList<>();

    public Pets(PetRules rules) {
        this.rules = rules;
    }

    public void hatch(UUID crawler, HostLineSource host) {
        if (byCrawler.containsKey(crawler)) {
            say(crawler, "pet.enough", host);
            return;
        }
        byCrawler.put(crawler, new Pet());
        pending.add(new Effect.ConsumePetEgg(crawler));
        say(crawler, "pet.hatched", host);
    }

    public void downed(UUID crawler, long now, HostLineSource host) {
        Pet pet = byCrawler.get(crawler);
        if (pet != null && pet.restsUntil == WELL) {
            pet.restsUntil = now + rules.restTicks();
            say(crawler, "pet.rests", host);
        }
    }

    public void tick(long now, HostLineSource host) {
        byCrawler.forEach((crawler, pet) -> {
            if (pet.restsUntil != WELL && now >= pet.restsUntil) {
                pet.restsUntil = WELL;
                say(crawler, "pet.awake", host);
            }
        });
    }

    public void showAgain(UUID crawler) {
        Pet pet = byCrawler.get(crawler);
        if (pet != null) {
            pet.shown = null;
        }
    }

    public void end(UUID crawler) {
        if (byCrawler.remove(crawler) != null) {
            dismissed.add(crawler);
        }
    }

    public Optional<PetState> of(UUID crawler, int level) {
        return Optional.ofNullable(byCrawler.get(crawler)).map(pet -> state(pet, level));
    }

    public List<Effect> updates(Set<UUID> present, ToIntFunction<UUID> level) {
        List<Effect> effects = new ArrayList<>(pending);
        pending.clear();
        dismissed.forEach(crawler -> effects.add(new Effect.DismissPet(crawler)));
        dismissed.clear();
        byCrawler.forEach((crawler, pet) -> {
            PetState state = state(pet, level.applyAsInt(crawler));
            if (present.contains(crawler) && !state.equals(pet.shown)) {
                pet.shown = state;
                effects.add(new Effect.ShowPet(crawler, state));
            }
        });
        return effects;
    }

    private PetState state(Pet pet, int level) {
        return new PetState(rules.formAt(level), pet.restsUntil != WELL);
    }

    private void say(UUID crawler, String topic, HostLineSource host) {
        host.lineFor(topic).ifPresent(line -> pending.add(new Effect.HostSays(crawler, line)));
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, SavedPet> pets = new HashMap<>();
        byCrawler.forEach((crawler, pet) -> pets.put(crawler, new SavedPet(pet.restsUntil)));
        return new Snapshot(pets);
    }

    @Override
    public void restore(Snapshot snapshot) {
        byCrawler.clear();
        snapshot.byCrawler().forEach((crawler, saved) -> {
            Pet pet = new Pet();
            pet.restsUntil = saved.restsUntil();
            byCrawler.put(crawler, pet);
        });
    }
}
