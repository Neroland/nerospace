package za.co.neroland.nerospace.suit;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
//?}

/**
 * Writes a piece's per-frame armour onto the stack (one item id carries every frame), and from 1.21.4 the frame's
 * worn look. A breached piece carries no armour. Server-side; the result rides vanilla equipment sync.
 */
public final class SuitArmor {

    //? if <1.20.5 {
    /*private static final String MARKER = "nerospace:suit_armor";
    *///?}

    private SuitArmor() {
    }

    public static EquipmentSlot slot(SuitPiece piece) {
        return switch (piece) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    /** Re-apply armour (and the worn asset) for this stack's frame and breach state. Cheap when unchanged. */
    public static void apply(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof SuitPieceItem item)) {
            return;
        }
        SuitPiece piece = item.piece();
        SuitFrame frame = SuitStacks.loadout(stack).frameEnum();
        boolean breached = SuitDurability.breached(stack.getDamageValue(), SuitDurability.max(piece, frame));
        SuitArmorMath.Values v = SuitArmorMath.of(frame, piece, breached);
        EquipmentSlot slot = slot(piece);
        //? if >=1.20.5 {
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        if (v.armor() > 0) {
            builder.add(Attributes.ARMOR, modifier("armor", piece, v.armor()), group);
        }
        if (v.toughness() > 0.0F) {
            builder.add(Attributes.ARMOR_TOUGHNESS, modifier("toughness", piece, v.toughness()), group);
        }
        if (v.knockback() > 0.0D) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, modifier("knockback", piece, v.knockback()), group);
        }
        ItemAttributeModifiers next = builder.build();
        if (!next.equals(stack.get(DataComponents.ATTRIBUTE_MODIFIERS))) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, next);
        }
        //?} else {
        /*int marker = SuitArmorMath.marker(frame, breached);
        if (stack.getTag() != null && stack.getTag().getInt(MARKER) == marker
                && stack.getTag().contains("AttributeModifiers")) {
            return;
        }
        stack.removeTagKey("AttributeModifiers");
        // An empty list still overrides the item's own armour, which is what a breached piece needs.
        stack.getOrCreateTag().put("AttributeModifiers", new net.minecraft.nbt.ListTag());
        if (v.armor() > 0) {
            stack.addAttributeModifier(Attributes.ARMOR, modifier("armor", piece, v.armor()), slot);
        }
        if (v.toughness() > 0.0F) {
            stack.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, modifier("toughness", piece, v.toughness()), slot);
        }
        if (v.knockback() > 0.0D) {
            stack.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, modifier("knockback", piece, v.knockback()), slot);
        }
        stack.getOrCreateTag().putInt(MARKER, marker);
        *///?}
        //? if >=1.21.4 {
        net.minecraft.resources.ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> asset =
                net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("nerospace",
                                SuitArmorMath.assetPath(frame)));
        net.minecraft.world.item.equipment.Equippable current = stack.get(DataComponents.EQUIPPABLE);
        if (current == null || !current.assetId().equals(java.util.Optional.of(asset))) {
            stack.set(DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(slot)
                    .setEquipSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON)
                    .setAsset(asset)
                    .build());
        }
        //?}
    }

    //? if >=1.21 {
    private static AttributeModifier modifier(String kind, SuitPiece piece, double amount) {
        return new AttributeModifier(net.minecraft.resources.Identifier.fromNamespaceAndPath("nerospace",
                "suit_" + kind + "." + piece.name().toLowerCase(java.util.Locale.ROOT)), amount,
                AttributeModifier.Operation.ADD_VALUE);
    }
    //?} else if >=1.20.5 {
    /*private static AttributeModifier modifier(String kind, SuitPiece piece, double amount) {
        return new AttributeModifier(uuid(kind, piece), "nerospace:suit_" + kind, amount,
                AttributeModifier.Operation.ADD_VALUE);
    }
    *///?} else {
    /*private static AttributeModifier modifier(String kind, SuitPiece piece, double amount) {
        return new AttributeModifier(uuid(kind, piece), "nerospace:suit_" + kind, amount,
                AttributeModifier.Operation.ADDITION);
    }
    *///?}

    //? if <1.21 {
    /*private static java.util.UUID uuid(String kind, SuitPiece piece) {
        return java.util.UUID.nameUUIDFromBytes(("nerospace:suit_" + kind + "." + piece.name())
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    *///?}
}
