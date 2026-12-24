package dev.crawlmode.engine.save;

public interface Saved<S extends Record> {
    S snapshot();

    void restore(S snapshot);
}
