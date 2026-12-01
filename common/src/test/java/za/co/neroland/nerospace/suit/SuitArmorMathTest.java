package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SuitArmorMathTest {

    @Test
    @DisplayName("Mk I is the old Tier 1 suit and Mk II the old Tier 2 / Thermal / Cryo suit")
    void convertedSuitsKeepTheirArmour() {
        int[] t1 = {3, 7, 6, 3};
        int[] t2 = {4, 8, 6, 4};
        SuitPiece[] pieces = {SuitPiece.HELMET, SuitPiece.CHEST, SuitPiece.LEGS, SuitPiece.BOOTS};
        for (int i = 0; i < pieces.length; i++) {
            SuitArmorMath.Values mk1 = SuitArmorMath.of(SuitFrame.MK1, pieces[i], false);
            assertEquals(t1[i], mk1.armor());
            assertEquals(1.5F, mk1.toughness());
            SuitArmorMath.Values mk2 = SuitArmorMath.of(SuitFrame.MK2, pieces[i], false);
            assertEquals(t2[i], mk2.armor());
            assertEquals(2.0F, mk2.toughness());
            assertEquals(0.0D, mk2.knockback());
        }
    }

    @Test
    @DisplayName("Mk III adds toughness, Mk IV adds more and knockback resistance, a breach gives nothing")
    void laterFramesAndBreach() {
        assertEquals(3.0F, SuitArmorMath.of(SuitFrame.MK3, SuitPiece.CHEST, false).toughness());
        SuitArmorMath.Values mk4 = SuitArmorMath.of(SuitFrame.MK4, SuitPiece.CHEST, false);
        assertEquals(4.0F, mk4.toughness());
        assertEquals(0.1D, mk4.knockback());
        assertEquals(SuitArmorMath.Values.NONE, SuitArmorMath.of(SuitFrame.MK4, SuitPiece.CHEST, true));
        assertEquals(SuitArmorMath.Values.NONE.armor(), SuitArmorMath.of(null, SuitPiece.HELMET, true).armor());
    }

    @Test
    void assetsAndMarkers() {
        assertEquals("suit_mk1", SuitArmorMath.assetPath(null));
        assertEquals("suit_mk4", SuitArmorMath.assetPath(SuitFrame.MK4));
        assertEquals(2, SuitArmorMath.marker(SuitFrame.MK1, false));
        assertEquals(9, SuitArmorMath.marker(SuitFrame.MK4, true));
    }
}
