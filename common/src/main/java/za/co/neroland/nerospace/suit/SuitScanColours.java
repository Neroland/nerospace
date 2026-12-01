package za.co.neroland.nerospace.suit;

/**
 * The outline colour a Survey Scanner mark gets, from the ore block's id path. Known ore families get a fixed
 * colour; anything else falls back to the block's map colour, and a grey map colour (most stone-hosted ores) falls
 * back to the scanner's own cyan. Pure: no block, level or player is read here.
 */
public final class SuitScanColours {

    /** The scanner's own colour, for ores with no family and a grey map colour. */
    public static final int DEFAULT = 0x55FFEE;

    private static final String[] FAMILY = {
        "ancient_debris", "netherite", "diamond", "emerald", "lapis", "redstone", "gold", "copper", "iron", "coal",
        "quartz", "amethyst", "nerosium", "nerosteel", "cindrite", "glacite", "titanium", "voidglass", "uranium",
        "clathrate", "helium", "deuterium", "oxidant", "methane",
    };
    private static final int[] COLOUR = {
        0xA0664B, 0xA0664B, 0x4AEDD9, 0x17DD62, 0x3D6BFF, 0xFF2A2A, 0xFCEE4B, 0xE77C56, 0xE0B48E, 0x9A9A9A,
        0xF2ECE2, 0xB98CF2, 0xB04DFF, 0xA8BCCF, 0xFF6A2A, 0x9AE8FF, 0xD5DCE8, 0x7A5CFF, 0x7CFF4E,
        0xC9F4FF, 0xFFF2A0, 0xB5D8FF, 0xFFB0E0, 0xD2F7C8,
    };

    private SuitScanColours() {
    }

    /**
     * The colour for an ore with this id path (e.g. {@code deepslate_iron_ore}) and this map colour (RGB, or a
     * negative value when unknown). The result is 0xRRGGBB.
     */
    public static int of(String path, int mapColour) {
        if (path != null) {
            for (int i = 0; i < FAMILY.length; i++) {
                if (path.contains(FAMILY[i])) {
                    return COLOUR[i];
                }
            }
        }
        if (mapColour <= 0 || grey(mapColour)) {
            return DEFAULT;
        }
        return mapColour & 0xFFFFFF;
    }

    /** A colour with too little saturation to tell ores apart (stone, deepslate, netherrack-dark greys). */
    static boolean grey(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 32;
    }
}
