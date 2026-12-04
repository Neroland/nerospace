package za.co.neroland.nerospace.route;

/**
 * Who may claim, manage and open a Cargo Pad (2.11.0) — pure decisions, no server, so they are unit-tested
 * directly. The caller asks Neroland Core's {@code ClaimChecks} about the pad's own block and passes the answers in:
 * {@code protectedGround} is {@code ClaimChecks.isProtected} and {@code mayInteract} is
 * {@code ClaimChecks.mayInteract} for the acting player (with no claims mod installed nothing is protected).
 *
 * <ul>
 *   <li><b>Claim</b> (sneak + empty hand): only an unowned pad, and on protected ground only by a player the claim
 *       lets act there. An ownerless pad inside someone else's claim (a colony's Spaceport) is therefore never
 *       taken by a passer-by.</li>
 *   <li><b>Manage</b> (rename, route, schedule, public/private): the owner always; anyone else only while the pad
 *       is unowned, and then on protected ground only with the claim's leave. A claim drawn later round a pad never
 *       locks its owner out.</li>
 *   <li><b>Open</b> (the screen, the hold and Launch): the owner always; anyone else unless the pad stands on
 *       protected ground the player may not act on.</li>
 * </ul>
 */
public final class CargoPadAccess {

    /** The outcome of one decision; the refusal says which message the player sees. */
    public enum Verdict {
        /** The action may go ahead. */
        ALLOWED,
        /** The pad belongs to someone else. */
        NOT_OWNER,
        /** The pad stands on claimed ground this player may not act on. */
        PROTECTED;

        public boolean allowed() {
            return this == ALLOWED;
        }
    }

    private CargoPadAccess() {
    }

    /** Whether the ground lets this player act: unprotected ground, or a claim that allows them. */
    static boolean groundAllows(boolean protectedGround, boolean mayInteract) {
        return !protectedGround || mayInteract;
    }

    /** Claiming an ownerless pad. */
    public static Verdict claim(boolean unowned, boolean protectedGround, boolean mayInteract) {
        if (!unowned) {
            return Verdict.NOT_OWNER;
        }
        return groundAllows(protectedGround, mayInteract) ? Verdict.ALLOWED : Verdict.PROTECTED;
    }

    /** Changing the pad's name, route, schedule or visibility. */
    public static Verdict manage(boolean owner, boolean unowned, boolean protectedGround, boolean mayInteract) {
        if (owner) {
            return Verdict.ALLOWED;
        }
        if (!unowned) {
            return Verdict.NOT_OWNER;
        }
        return groundAllows(protectedGround, mayInteract) ? Verdict.ALLOWED : Verdict.PROTECTED;
    }

    /** Opening the pad's screen (the hold and the Launch button). */
    public static Verdict open(boolean owner, boolean protectedGround, boolean mayInteract) {
        if (owner) {
            return Verdict.ALLOWED;
        }
        return groundAllows(protectedGround, mayInteract) ? Verdict.ALLOWED : Verdict.PROTECTED;
    }
}
