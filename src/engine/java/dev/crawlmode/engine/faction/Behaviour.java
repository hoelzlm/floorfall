package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.Locale;
import java.util.stream.Stream;

public enum Behaviour {
    WALKER, MACHINE, RIDER, FLYER, GHOST, STILL, BLIND, PARCEL, STALKER, CHAMPION, SHADE, PERFORMER, PROP;

    static Behaviour parse(OptionLine.Options options) {
        Behaviour behaviour = !options.has("behaviour") ? WALKER : Stream.of(values())
                .filter(known -> known.name().toLowerCase(Locale.ROOT).equals(options.text("behaviour"))).findFirst()
                .orElseThrow(() -> new DataFormatException("unknown behaviour '" + options.text("behaviour") + "'"));
        if ((behaviour == FLYER) != options.has("hover")) {
            throw new DataFormatException("behaviour=flyer and 'hover' belong together");
        }
        return behaviour;
    }
}
