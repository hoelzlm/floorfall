package dev.crawlmode.engine.audience;

import java.util.List;
import java.util.Locale;

public record AudienceView(long viewers, Trend trend, long nextMilestone, List<Backer> backers) {
    private static final long THOUSAND = 1000;
    private static final long MILLION = THOUSAND * THOUSAND;
    private static final long TENTHS_BELOW = 10;

    public record Backer(String brand, int colour, int gifts) {}

    public AudienceView {
        backers = List.copyOf(backers);
    }

    public static String count(long viewers) {
        if (viewers < THOUSAND) {
            return String.valueOf(viewers);
        }
        return viewers < MILLION ? shortened(viewers, THOUSAND, "K") : shortened(viewers, MILLION, "M");
    }

    private static String shortened(long viewers, long unit, String suffix) {
        long tenths = viewers * 10 / unit;
        return tenths >= TENTHS_BELOW * 10 || tenths % 10 == 0 ? tenths / 10 + suffix
                : String.format(Locale.ROOT, "%d.%d%s", tenths / 10, tenths % 10, suffix);
    }
}
