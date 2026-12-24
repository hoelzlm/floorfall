package dev.crawlmode.gametest;

import java.util.List;
import java.util.stream.IntStream;

record TestPart(int number, int parts) {
    static final String PROPERTY = "crawlmode.gametest.part";
    static final String ALL = "1/1";

    TestPart {
        if (number < 1 || number > parts) {
            throw new IllegalArgumentException("There is no part " + number + " of " + parts);
        }
    }

    static TestPart parse(String text) {
        String[] fields = text.split("/", 2);
        return new TestPart(Integer.parseInt(fields[0]), Integer.parseInt(fields[1]));
    }

    <T> List<T> of(List<T> tests) {
        return IntStream.range(0, tests.size()).filter(i -> i % parts == number - 1).mapToObj(tests::get).toList();
    }

    @Override
    public String toString() {
        return number + "/" + parts;
    }
}
