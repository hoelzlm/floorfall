package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.magic.KnownSpell;
import dev.crawlmode.engine.magic.Spellbook;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SpellbookPayload(Optional<Spellbook> book) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SpellbookPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spellbook"));
    public static final StreamCodec<FriendlyByteBuf, SpellbookPayload> CODEC =
            StreamCodec.ofMember(SpellbookPayload::write, SpellbookPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(book.isPresent());
        book.ifPresent(shown -> {
            buf.writeVarInt(shown.spells().size());
            for (KnownSpell spell : shown.spells()) {
                buf.writeUtf(spell.id());
                buf.writeVarInt(spell.rank());
                buf.writeVarInt(spell.experience());
                buf.writeVarInt(spell.experienceForNextRank());
                buf.writeVarInt(spell.cost());
                buf.writeVarInt(spell.cooldown());
                buf.writeVarInt(spell.cooldownLeft());
            }
            buf.writeVarInt(shown.selectedIndex());
        });
    }

    private static SpellbookPayload read(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return new SpellbookPayload(Optional.empty());
        }
        List<KnownSpell> spells = new ArrayList<>();
        int known = buf.readVarInt();
        for (int i = 0; i < known; i++) {
            spells.add(new KnownSpell(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt()));
        }
        return new SpellbookPayload(Optional.of(new Spellbook(spells, buf.readVarInt())));
    }

    @Override
    public CustomPacketPayload.Type<SpellbookPayload> type() {
        return TYPE;
    }
}
