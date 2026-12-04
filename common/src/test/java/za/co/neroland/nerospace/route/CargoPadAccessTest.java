package za.co.neroland.nerospace.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.route.CargoPadAccess.Verdict;

/** Who may claim, manage and open a Cargo Pad on claimed ground — pure functions, no server. */
class CargoPadAccessTest {

    @Test
    @DisplayName("claim: an ownerless pad on open ground goes to whoever claims it")
    void claimOpenGround() {
        assertEquals(Verdict.ALLOWED, CargoPadAccess.claim(true, false, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.claim(true, false, true));
    }

    @Test
    @DisplayName("claim: on protected ground only a player the claim lets act there")
    void claimProtectedGround() {
        assertEquals(Verdict.PROTECTED, CargoPadAccess.claim(true, true, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.claim(true, true, true));
    }

    @Test
    @DisplayName("claim: an owned pad is never claimed, whatever the ground")
    void claimOwned() {
        assertEquals(Verdict.NOT_OWNER, CargoPadAccess.claim(false, false, true));
        assertEquals(Verdict.NOT_OWNER, CargoPadAccess.claim(false, true, true));
        assertEquals(Verdict.NOT_OWNER, CargoPadAccess.claim(false, true, false));
    }

    @Test
    @DisplayName("manage: the owner is never locked out, even by a claim drawn later")
    void manageOwner() {
        assertEquals(Verdict.ALLOWED, CargoPadAccess.manage(true, false, false, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.manage(true, false, true, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.manage(true, false, true, true));
    }

    @Test
    @DisplayName("manage: another player's pad stays theirs")
    void manageNotOwner() {
        assertEquals(Verdict.NOT_OWNER, CargoPadAccess.manage(false, false, false, true));
        assertEquals(Verdict.NOT_OWNER, CargoPadAccess.manage(false, false, true, true));
    }

    @Test
    @DisplayName("manage: an ownerless pad follows the claim rule")
    void manageUnowned() {
        assertEquals(Verdict.ALLOWED, CargoPadAccess.manage(false, true, false, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.manage(false, true, true, true));
        assertEquals(Verdict.PROTECTED, CargoPadAccess.manage(false, true, true, false));
    }

    @Test
    @DisplayName("open: the owner always; others unless the claim keeps them out")
    void open() {
        assertEquals(Verdict.ALLOWED, CargoPadAccess.open(true, true, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.open(false, false, false));
        assertEquals(Verdict.ALLOWED, CargoPadAccess.open(false, true, true));
        assertEquals(Verdict.PROTECTED, CargoPadAccess.open(false, true, false));
    }

    @Test
    @DisplayName("verdicts: only ALLOWED allows")
    void verdicts() {
        assertTrue(Verdict.ALLOWED.allowed());
        assertFalse(Verdict.NOT_OWNER.allowed());
        assertFalse(Verdict.PROTECTED.allowed());
        assertTrue(CargoPadAccess.groundAllows(false, false));
        assertFalse(CargoPadAccess.groundAllows(true, false));
    }
}
