package dev.crawlmode.engine.feat;

public enum Feat {
    LEVEL("level"),
    SPELLS_KNOWN("spells.known"),
    SPELL_RANK("spells.rank"),
    SIGNATURE_WEAPONS("kill.signature"),
    KILLS("kills"),
    EXPLOSION_KILLS("kill.explosion"),
    OWN_BLASTS("hurt.own-blast"),
    VIEWERS("viewers"),
    CRATES_OPENED("crates.opened"),
    GOODS_BOUGHT("goods.bought"),
    COINS_SPENT("coins.spent"),
    PETS_HATCHED("pet.hatched"),
    PET_RESTS("pet.rests"),
    BOSSES_KILLED("kill.boss"),
    CALLINGS_BEGUN("calling.begun");

    private final String key;

    Feat(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public boolean reaches(String trigger, long amount) {
        String prefix = key + ".";
        if (!trigger.startsWith(prefix)) {
            return false;
        }
        String wanted = trigger.substring(prefix.length());
        return wanted.matches("[1-9][0-9]{0,8}") && Long.parseLong(wanted) <= amount;
    }
}
