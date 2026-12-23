package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.progression.Bonus;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.Stat;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CharacterSheetPayload(Optional<CharacterSheet> sheet) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CharacterSheetPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "character_sheet"));
    public static final StreamCodec<FriendlyByteBuf, CharacterSheetPayload> CODEC =
            StreamCodec.ofMember(CharacterSheetPayload::write, CharacterSheetPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(sheet.isPresent());
        sheet.ifPresent(shown -> {
            buf.writeVarInt(shown.level());
            buf.writeVarInt(shown.experience());
            buf.writeVarInt(shown.experienceForNextLevel());
            buf.writeVarInt(shown.unspentPoints());
            buf.writeVarInt(shown.maxStat());
            buf.writeVarInt(shown.mana());
            buf.writeVarInt(shown.maxMana());
            for (Stat stat : Stat.values()) {
                buf.writeVarInt(shown.stat(stat));
            }
            for (Bonus bonus : Bonus.values()) {
                buf.writeDouble(shown.bonus(bonus));
            }
        });
    }

    private static CharacterSheetPayload read(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return new CharacterSheetPayload(Optional.empty());
        }
        int level = buf.readVarInt();
        int experience = buf.readVarInt();
        int experienceForNextLevel = buf.readVarInt();
        int unspentPoints = buf.readVarInt();
        int maxStat = buf.readVarInt();
        int mana = buf.readVarInt();
        int maxMana = buf.readVarInt();
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            stats.put(stat, buf.readVarInt());
        }
        Map<Bonus, Double> bonuses = new EnumMap<>(Bonus.class);
        for (Bonus bonus : Bonus.values()) {
            bonuses.put(bonus, buf.readDouble());
        }
        return new CharacterSheetPayload(Optional.of(new CharacterSheet(level, experience, experienceForNextLevel,
                unspentPoints, maxStat, mana, maxMana, stats, bonuses)));
    }

    @Override
    public CustomPacketPayload.Type<CharacterSheetPayload> type() {
        return TYPE;
    }
}
