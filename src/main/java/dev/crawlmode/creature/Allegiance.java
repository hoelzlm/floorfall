package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.MobDef;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public final class Allegiance {
    private static final String TAG_FACTION = "crawlmode_faction:";
    private static final String TAG_ABILITY = "crawlmode_ability:";

    private Allegiance() {}

    public static void enlist(Mob mob, MobDef def) {
        mob.addTag(TAG_FACTION + def.factionId());
        for (Ability ability : def.abilities()) {
            mob.addTag(TAG_ABILITY + ability.id());
        }
    }

    public static Optional<String> factionOf(Entity entity) {
        return tagged(entity, TAG_FACTION).stream().findFirst();
    }

    public static boolean sameFaction(Entity one, Entity other) {
        return factionOf(one).isPresent() && factionOf(one).equals(factionOf(other));
    }

    static List<String> abilitiesOf(Entity entity) {
        return tagged(entity, TAG_ABILITY);
    }

    private static List<String> tagged(Entity entity, String prefix) {
        return entity.entityTags().stream().filter(tag -> tag.startsWith(prefix)).map(tag -> tag.substring(prefix.length())).toList();
    }
}
