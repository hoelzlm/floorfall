package dev.crawlmode.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface CrawlGameTest {
    int maxTicks() default 200;

    boolean ownCrawl() default false;
}
