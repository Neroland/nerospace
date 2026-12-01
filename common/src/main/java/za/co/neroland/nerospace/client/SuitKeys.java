package za.co.neroland.nerospace.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
//? if >=1.21.9 {
import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;
//?}

/**
 * The rebindable Pathfinder Suit keys, in the Nerospace controls category. Each loader registers {@link #all()}
 * on client init (NeoForge / Forge {@code RegisterKeyMappingsEvent}, Fabric's key-mapping helper) and
 * {@link SuitClient#tick()} polls them. Client-only: load from client code only.
 */
public final class SuitKeys {

    //? if >=1.21.9 {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "nerospace"));
    /** Opens the Suit Panel (module toggles). */
    public static final KeyMapping PANEL = new KeyMapping("key.nerospace.suit_panel", InputConstants.KEY_V, CATEGORY);
    /** Held: Flight Harness air brake. */
    public static final KeyMapping BRAKE = new KeyMapping("key.nerospace.suit_brake", InputConstants.KEY_Z, CATEGORY);
    /** Fires the helmet's Survey Scanner (same checks and cost as the Suit Panel button). */
    public static final KeyMapping SCANNER = new KeyMapping("key.nerospace.suit_scanner", InputConstants.KEY_B,
            CATEGORY);
    //?} else {
    /*private static final String CATEGORY = "key.categories.nerospace";
    public static final KeyMapping PANEL = new KeyMapping("key.nerospace.suit_panel", InputConstants.Type.KEYSYM,
            InputConstants.KEY_V, CATEGORY);
    public static final KeyMapping BRAKE = new KeyMapping("key.nerospace.suit_brake", InputConstants.Type.KEYSYM,
            InputConstants.KEY_Z, CATEGORY);
    public static final KeyMapping SCANNER = new KeyMapping("key.nerospace.suit_scanner", InputConstants.Type.KEYSYM,
            InputConstants.KEY_B, CATEGORY);
    *///?}

    private SuitKeys() {
    }

    public static KeyMapping[] all() {
        return new KeyMapping[] {PANEL, BRAKE, SCANNER};
    }
}
