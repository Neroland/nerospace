package za.co.neroland.nerospace.suit;

import java.util.List;

import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/**
 * Display Pathfinder Suits for the showcase builds (the Nero Mods Demo exhibit and {@code /nerospace gallery}). Each
 * frame is fitted the way a player would fit it for its world. Nothing about any player is read or stored.
 */
public final class SuitDisplay {

    private SuitDisplay() {
    }

    /** Puts a full Pathfinder Suit of {@code frame} on {@code stand}, fitted for the world that frame is made for. */
    public static void dress(ArmorStand stand, SuitFrame frame) {
        List<String> none = List.of();
        List<String> rad = List.of(SuitIds.RAD_LINING);
        switch (frame) {
            case MK1 -> dress(stand, frame, "", none,
                    List.of(SuitIds.NIGHT_VISOR), List.of(SuitIds.LIFE_SUPPORT_TANK),
                    List.of(), List.of(SuitIds.SHOCK_ABSORBERS));
            case MK2 -> dress(stand, frame, SuitIds.THERMAL_WEAVE, rad,
                    List.of(SuitIds.SURVEY_SCANNER, SuitIds.NIGHT_VISOR),
                    List.of(SuitIds.O2_RECLAIMER, SuitIds.POWER_CELL),
                    List.of(SuitIds.STRIDE_SERVOS), List.of(SuitIds.SHOCK_ABSORBERS));
            case MK3 -> dress(stand, frame, SuitIds.CRYO_WEAVE, rad,
                    List.of(SuitIds.SURVEY_SCANNER, SuitIds.NIGHT_VISOR),
                    List.of(SuitIds.JUMP_JET, SuitIds.KINETIC_SHIELD, SuitIds.POWER_CELL),
                    List.of(SuitIds.LEAP_SERVOS, SuitIds.STRIDE_SERVOS),
                    List.of(SuitIds.GLIDE_FINS, SuitIds.SHOCK_ABSORBERS));
            default -> dress(stand, frame, SuitIds.ADAPTIVE_WEAVE, rad,
                    List.of(SuitIds.SURVEY_SCANNER, SuitIds.NIGHT_VISOR, SuitIds.SPORE_FILTER),
                    List.of(SuitIds.FLIGHT_HARNESS, SuitIds.POWER_CELL, SuitIds.KINETIC_SHIELD),
                    List.of(SuitIds.LEAP_SERVOS, SuitIds.STRIDE_SERVOS),
                    List.of(SuitIds.GLIDE_FINS, SuitIds.SHOCK_ABSORBERS, SuitIds.SHOCK_ABSORBERS));
        }
    }

    private static void dress(ArmorStand stand, SuitFrame frame, String weave, List<String> linings,
            List<String> helmet, List<String> chest, List<String> legs, List<String> boots) {
        piece(stand, SuitPiece.HELMET, frame, weave, linings, helmet);
        piece(stand, SuitPiece.CHEST, frame, weave, linings, chest);
        piece(stand, SuitPiece.LEGS, frame, weave, linings, legs);
        piece(stand, SuitPiece.BOOTS, frame, weave, linings, boots);
    }

    private static void piece(ArmorStand stand, SuitPiece piece, SuitFrame frame, String weave, List<String> linings,
            List<String> modules) {
        stand.setItemSlot(SuitArmor.slot(piece), displayPiece(piece, frame, weave, linings, modules));
    }

    /** A display Pathfinder piece with the given weave, linings and modules installed and on, the chest charged. */
    private static ItemStack displayPiece(SuitPiece piece, SuitFrame frame, String weave, List<String> linings,
            List<String> modules) {
        ItemStack stack = new ItemStack(SuitItems.pieceItem(piece));
        int toggles = modules.isEmpty() ? 0 : (1 << modules.size()) - 1;
        SuitStacks.setLoadout(stack, new SuitLoadout(frame.ordinal(), weave, linings, modules, toggles, -1, 0));
        if (piece == SuitPiece.CHEST) {
            SuitStacks.setCore(stack, SuitStacks.core(stack).withEnergy(SuitEnergyMath.capacity(frame,
                    SuitStacks.loadout(stack).moduleCount(SuitIds.POWER_CELL), 1.0D)));
        }
        return stack;
    }
}
