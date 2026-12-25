package dev.crawlmode.engine.party;

import java.util.ArrayList;
import java.util.List;

public final class Purse {
    private Purse() {}

    public static List<Integer> shares(int coins, int members, int luckiest) {
        int pot = coins * Math.min(members, Parties.MOST_COIN_TIMES);
        List<Integer> shares = new ArrayList<>();
        for (int i = 0; i < members; i++) {
            shares.add(pot / members + (Math.floorMod(i - luckiest, members) < pot % members ? 1 : 0));
        }
        return shares;
    }
}
