package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.stairwell.Motion;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class FloorStyle {
    private static final String GATE = "gate";
    private static final Set<String> PARTS = Set.of("wall", "base", "floor", "ceiling", "beam", "pillar", "lamp", "step", "runner", "shaft",
            "frame", "rail", "post", "deep", "house", "timber", "footing", "plant", "lantern");
    private static final Pattern MENTION = Pattern.compile("@([a-z]+)(?:\\[([^]]*)])?");
    private static final Pattern BLOCK = Pattern.compile("[a-z0-9_]+:[a-z0-9_/]+(\\[[a-z0-9_=,]+])?");
    private static final Pattern FALLING = Pattern.compile("[a-z0-9_]+:((red_)?sand|gravel|suspicious_.*|.*_concrete_powder|.*anvil|scaffolding|pointed_dripstone)(\\[.*)?");
    private static final Pattern COLOUR = Pattern.compile("[0-9A-F]{6}");
    private static final int HEX = 16;

    private final Map<String, List<String>> blocks;
    private final GateLook gate;

    private FloorStyle(Map<String, List<String>> blocks, GateLook gate) {
        this.blocks = blocks;
        this.gate = gate;
    }

    public static FloorStyle shipped(FloorSpec spec) {
        return load(FloorFile.STYLE.of(spec));
    }

    static FloorStyle load(DataFile file) {
        Map<String, List<String>> blocks = new HashMap<>();
        GateLook[] gate = new GateLook[1];
        file.forEachLine(line -> {
            List<String> parts = List.of(line.split("\\s*\\|\\s*", -1));
            String role = parts.getFirst();
            List<String> values = parts.subList(1, parts.size());
            if (role.equals(GATE)) {
                require(gate[0] == null, "'gate' is already set");
                gate[0] = gateOf(values);
                return;
            }
            require(PARTS.contains(role), "unknown part '" + role + "'");
            require(values.size() == 1, "expected blocks after '" + role + "'");
            List<String> mix = List.of(values.getFirst().split("\\s+"));
            mix.forEach(block -> require(BLOCK.matcher(block).matches(), "not a block: '" + block + "'"));
            mix.forEach(block -> require(!FALLING.matcher(block).matches(), "would fall: '" + block + "'"));
            require(blocks.putIfAbsent(role, mix) == null, "'" + role + "' is already set");
        });
        Stream.concat(PARTS.stream().filter(part -> !blocks.containsKey(part)).sorted(), Stream.of(GATE).filter(part -> gate[0] == null))
                .findFirst().ifPresent(part -> {
                    throw new DataFormatException(file.path() + ": missing '" + part + "'");
                });
        return new FloorStyle(Map.copyOf(blocks), gate[0]);
    }

    private static GateLook gateOf(List<String> values) {
        require(values.size() == 4, "expected 'gate | picture | rises or parts | RRGGBB | what lies beyond'");
        require(Stream.of(Motion.values()).anyMatch(motion -> nameOf(motion).equals(values.get(1))), "a gate 'rises' or 'parts', not '" + values.get(1) + "'");
        require(COLOUR.matcher(values.get(2)).matches(), "not a colour: '" + values.get(2) + "'");
        return new GateLook(values.getFirst(), Motion.valueOf(values.get(1).toUpperCase(Locale.ROOT)), Integer.parseInt(values.get(2), HEX), values.get(3));
    }

    private static String nameOf(Motion motion) {
        return motion.name().toLowerCase(Locale.ROOT);
    }

    private static void require(boolean holds, String otherwise) {
        if (!holds) {
            throw new DataFormatException(otherwise);
        }
    }

    public GateLook gate() {
        return gate;
    }

    String dress(String shape) {
        return MENTION.matcher(shape).replaceAll(mention -> Matcher.quoteReplacement(blocksFor(mention.group(1), mention.group(2))));
    }

    private String blocksFor(String role, String states) {
        List<String> known = blocks.get(role);
        if (known == null) {
            throw new FloorTemplateFormatException("No Floor states a block for '@" + role + "'");
        }
        return known.stream().map(block -> withStates(block, states)).collect(Collectors.joining(" "));
    }

    private static String withStates(String block, String states) {
        if (states == null) {
            return block;
        }
        return block.endsWith("]") ? block.substring(0, block.length() - 1) + "," + states + "]" : block + "[" + states + "]";
    }
}
