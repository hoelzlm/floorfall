package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;

public record AppliedEffect(String effect, int level, int ticks) {
    static AppliedEffect parse(String text) {
        String[] parts = text.split(":");
        if (parts.length != 4 || !OptionLine.isId(parts[0] + ":" + parts[1])) {
            throw new DataFormatException("effect must look like minecraft:slowness:LEVEL:TICKS, not '" + text + "'");
        }
        return new AppliedEffect(parts[0] + ":" + parts[1], OptionLine.wholeNumber(parts[2], "effect level"),
                OptionLine.wholeNumber(parts[3], "effect ticks"));
    }
}
