package dev.crawlmode.engine.feat;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.ModId;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.save.Saved;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class FeatLog implements Saved<FeatLog.Snapshot> {
    public record Reached(UUID crawler, Feat feat, long amount) {}

    private record SavedRecord(Map<Feat, Long> totals, Set<String> weapons) {}

    public record Snapshot(Map<UUID, SavedRecord> byCrawler) {
        public static final Snapshot NONE = new Snapshot(Map.of());

        public Snapshot {
            byCrawler = Map.copyOf(byCrawler);
        }
    }

    private static final class Record {
        private final Map<Feat, Long> totals = new EnumMap<>(Feat.class);
        private final Set<String> weapons = new HashSet<>();
    }

    private final Set<String> signatureWeapons;
    private final Map<UUID, Record> byCrawler = new HashMap<>();

    public FeatLog(Arsenal arsenal) {
        signatureWeapons = arsenal.weapons().stream().map(weapon -> ModId.of(weapon.id()))
                .collect(Collectors.toUnmodifiableSet());
    }

    public void forget() {
        byCrawler.clear();
    }

    public Optional<Reached> killed(UUID crawler, KillStyle style) {
        return style == KillStyle.EXPLOSION ? Optional.of(add(crawler, Feat.EXPLOSION_KILLS, 1)) : Optional.empty();
    }

    public Optional<Reached> bossKilled(UUID crawler) {
        return Optional.of(add(crawler, Feat.BOSSES_KILLED, 1));
    }

    public Optional<Reached> killedWith(UUID crawler, String weapon) {
        Set<String> used = recordOf(crawler).weapons;
        return signatureWeapons.contains(weapon) && used.add(weapon)
                ? Optional.of(new Reached(crawler, Feat.SIGNATURE_WEAPONS, used.size())) : Optional.empty();
    }

    public Optional<Reached> hurt(UUID crawler, double healthShare, boolean byOwnBlast) {
        return byOwnBlast && healthShare > 0 ? Optional.of(add(crawler, Feat.OWN_BLASTS, 1)) : Optional.empty();
    }

    public List<Reached> seenIn(List<Effect> effects) {
        return effects.stream().map(this::seenIn).flatMap(Optional::stream).toList();
    }

    private Optional<Reached> seenIn(Effect effect) {
        return switch (effect) {
            case Effect.ShowCharacterSheet show -> Optional.of(new Reached(show.crawler(), Feat.LEVEL, show.sheet().level()));
            case Effect.ShowSpellbook show ->
                    Optional.of(new Reached(show.crawler(), Feat.SPELLS_KNOWN, show.book().spells().size()));
            case Effect.SpellRankedUp up -> Optional.of(new Reached(up.crawler(), Feat.SPELL_RANK, up.rank()));
            case Effect.ShowAudience show -> Optional.of(new Reached(show.crawler(), Feat.VIEWERS, show.view().viewers()));
            case Effect.OpenSponsorCrate open -> Optional.of(add(open.crawler(), Feat.CRATES_OPENED, 1));
            case Effect.HandGoods goods -> Optional.of(add(goods.crawler(), Feat.GOODS_BOUGHT, 1));
            case Effect.TakeCoins take -> Optional.of(add(take.crawler(), Feat.COINS_SPENT, take.coins()));
            case Effect.CallingBegins begins -> Optional.of(add(begins.crawler(), Feat.CALLINGS_BEGUN, 1));
            case Effect.ConsumePetEgg egg -> Optional.of(add(egg.crawler(), Feat.PETS_HATCHED, 1));
            case Effect.ShowPet show when show.pet().resting() -> Optional.of(add(show.crawler(), Feat.PET_RESTS, 1));
            default -> Optional.empty();
        };
    }

    private Reached add(UUID crawler, Feat feat, long amount) {
        return new Reached(crawler, feat, recordOf(crawler).totals.merge(feat, amount, Long::sum));
    }

    private Record recordOf(UUID crawler) {
        return byCrawler.computeIfAbsent(crawler, id -> new Record());
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, SavedRecord> records = new HashMap<>();
        byCrawler.forEach((crawler, record) ->
                records.put(crawler, new SavedRecord(Map.copyOf(record.totals), Set.copyOf(record.weapons))));
        return new Snapshot(records);
    }

    @Override
    public void restore(Snapshot snapshot) {
        byCrawler.clear();
        snapshot.byCrawler().forEach((crawler, saved) -> {
            Record record = recordOf(crawler);
            record.totals.putAll(saved.totals());
            record.weapons.addAll(saved.weapons());
        });
    }
}
