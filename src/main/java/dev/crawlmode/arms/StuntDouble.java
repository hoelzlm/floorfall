package dev.crawlmode.arms;

import dev.crawlmode.engine.arms.ArmourSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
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

final class StuntDouble {
    private static final ArmourSet SET = Arms.ARSENAL.armour();
    private static final List<EquipmentSlot> SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final int ENCHANTABILITY = 14;
    private static final float TOUGHNESS = 1.5F;

    private StuntDouble() {}

    static ArmorMaterial material() {
        return new ArmorMaterial(SET.durability(),
                Map.of(ArmorType.HELMET, SET.helmet(), ArmorType.CHESTPLATE, SET.chestplate(),
                        ArmorType.LEGGINGS, SET.leggings(), ArmorType.BOOTS, SET.boots()),
                ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_LEATHER, TOUGHNESS, 0, ItemTags.REPAIRS_LEATHER_ARMOR,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Arms.id(SET.id())));
    }

    static int piecesWorn(LivingEntity wearer) {
        return (int) SLOTS.stream().filter(slot -> wearer.getItemBySlot(slot).getItem() instanceof Piece).count();
    }

    static double ownBlast(LivingEntity thrower, double damage) {
        return SET.ownBlast(damage, piecesWorn(thrower));
    }

    static void register(BiPredicate<UUID, Integer> rescue) {
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Pre event) -> {
            if (!(event.getEntity() instanceof ServerPlayer crawler)
                    || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            float life = crawler.getHealth() + crawler.getAbsorptionAmount();
            if (event.getNewDamage() >= life && rescue.test(crawler.getUUID(), piecesWorn(crawler))) {
                event.setNewDamage(Math.max(0, life - 1));
                Show.puff(crawler.level(), ParticleTypes.TOTEM_OF_UNDYING, crawler.getBoundingBox().getCenter(), 60, 0.4, 0.4);
                Show.sound(crawler, SoundEvents.TOTEM_USE, 1.0F, 1.2F);
                crawler.sendOverlayMessage(Component.translatable("message.crawlmode.stunt_double"));
            }
        });
    }

    static final class Piece extends Item {
        Piece(ArmorType type, Item.Properties properties) {
            super(properties.humanoidArmor(material(), type).rarity(Rarity.EPIC));
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                Consumer<Component> lines, TooltipFlag flag) {
            ArmsTooltip.set(this, SET, lines);
        }
    }
}
