package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.arms.ArmourSet;
import dev.crawlmode.engine.arms.SetPower;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

final class ArmourSets {
    private static final int ENCHANTABILITY = 14;
    private static final float TOUGHNESS = 1.5F;

    private ArmourSets() {}

    static ArmorMaterial material(ArmourSet set) {
        return new ArmorMaterial(set.durability(),
                Map.of(ArmorType.HELMET, set.helmet(), ArmorType.CHESTPLATE, set.chestplate(),
                        ArmorType.LEGGINGS, set.leggings(), ArmorType.BOOTS, set.boots()),
                ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_LEATHER, TOUGHNESS, 0, ItemTags.REPAIRS_LEATHER_ARMOR,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Arms.id(set.id())));
    }

    static int piecesWorn(LivingEntity wearer, Class<? extends SetPower> power) {
        return (int) Stream.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
                .filter(slot -> wearer.getItemBySlot(slot).getItem() instanceof Piece piece && power.isInstance(piece.set.power())).count();
    }

    static <T extends SetPower> Optional<T> powerOf(LivingEntity wearer, Class<T> power) {
        return ArmourSet.isComplete(piecesWorn(wearer, power)) ? Optional.of(Arms.ARSENAL.power(power)) : Optional.empty();
    }

    static double ownBlast(LivingEntity thrower, double damage) {
        return powerOf(thrower, SetPower.Rescue.class).map(rescue -> rescue.ownBlast(damage)).orElse(damage);
    }

    static void register(BiPredicate<UUID, Integer> rescue) {
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Pre event) -> {
            if (!(event.getEntity() instanceof ServerPlayer crawler)
                    || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            float life = crawler.getHealth() + crawler.getAbsorptionAmount();
            if (event.getNewDamage() >= life && rescue.test(crawler.getUUID(), piecesWorn(crawler, SetPower.Rescue.class))) {
                event.setNewDamage(Math.max(0, life - 1));
                Show.puff(crawler.level(), ParticleTypes.TOTEM_OF_UNDYING, crawler.getBoundingBox().getCenter(), 60, 0.4, 0.4);
                Show.sound(crawler, SoundEvents.TOTEM_USE, 1.0F, 1.2F);
                crawler.sendOverlayMessage(Component.translatable("message.crawlmode.stunt_double"));
            }
        });
    }

    static final class Piece extends Item {
        private final ArmourSet set;

        Piece(ArmourSet set, ArmorType type, Item.Properties properties) {
            super(properties.humanoidArmor(material(set), type).rarity(Rarity.EPIC));
            this.set = set;
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                Consumer<Component> lines, TooltipFlag flag) {
            ArmsTooltip.set(this, set, lines);
        }
    }
}
