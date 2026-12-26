package za.co.neroland.nerospace.suit;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The plain-language explanation of a suit module, weave, lining or frame plating, shared by the item tooltip and
 * the Suit Panel. One or two hand-written lines per id ({@code item.nerospace.<id>.tooltip} and an optional
 * {@code .tooltip.2}), then where it fits and how it is switched, both read from {@link SuitSlotRules} so they
 * always match what the Fabricator accepts. Safe on a dedicated server: no client class is referenced (the Suit
 * Panel key is named through a keybind component, which shows the player's own binding).
 */
public final class SuitModuleInfo {

    /** The Suit Panel key mapping's name (the client's {@code SuitKeys.PANEL}). */
    public static final String PANEL_KEY = "key.nerospace.suit_panel";
    /** The Survey Scanner key mapping's name (the client's {@code SuitKeys.SCANNER}). */
    public static final String SCANNER_KEY = "key.nerospace.suit_scanner";

    /** Ids named in {@link SuitIds} that are not registered as items in this release, so have nothing to hover. */
    public static final Set<String> RESERVED = Set.of(SuitIds.EVA_THRUSTERS,
            SuitIds.TOOL_LINK, SuitIds.UPLINK_VISOR, SuitIds.MAG_CLAMPS);

    /** Every installable item that carries an explanation. */
    public static final List<String> DESCRIBED = List.of(SuitIds.THERMAL_WEAVE, SuitIds.CRYO_WEAVE,
            SuitIds.ADAPTIVE_WEAVE, SuitIds.RAD_LINING, SuitIds.ACID_LINING, SuitIds.PRESSURE_LINING,
            SuitIds.LIFE_SUPPORT_TANK, SuitIds.O2_RECLAIMER,
            SuitIds.POWER_CELL, SuitIds.SOLAR_SKIN, SuitIds.KINETIC_SHIELD, SuitIds.JUMP_JET, SuitIds.FLIGHT_HARNESS,
            SuitIds.HARDPOINT, SuitIds.NIGHT_VISOR, SuitIds.SURVEY_SCANNER, SuitIds.SPORE_FILTER,
            SuitIds.STRIDE_SERVOS, SuitIds.LEAP_SERVOS, SuitIds.SHOCK_ABSORBERS, SuitIds.GLIDE_FINS,
            SuitIds.MAG_BOOTS, SuitIds.MANOEUVRING_THRUSTER, SuitIds.RAD_GAUGE,
            SuitIds.PLATING_MK2, SuitIds.PLATING_MK3, SuitIds.PLATING_MK4);

    /**
     * Modules that work whenever they are fitted: the server reads them without the Suit Panel switch. Every other
     * module only works while switched on.
     */
    public static final Set<String> ALWAYS_ON = Set.of(SuitIds.LIFE_SUPPORT_TANK, SuitIds.O2_RECLAIMER,
            SuitIds.POWER_CELL, SuitIds.SOLAR_SKIN, SuitIds.JUMP_JET, SuitIds.FLIGHT_HARNESS);

    private SuitModuleInfo() {
    }

    /** {@code nerospace:jump_jet} to {@code item.nerospace.jump_jet.tooltip}. */
    public static String key(String id) {
        int colon = id.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : id.substring(0, colon);
        return "item." + namespace + "." + id.substring(colon + 1) + ".tooltip";
    }

    public static boolean described(String id) {
        return id != null && DESCRIBED.contains(id);
    }

    private static boolean plating(String id) {
        return SuitIds.PLATING_MK2.equals(id) || SuitIds.PLATING_MK3.equals(id) || SuitIds.PLATING_MK4.equals(id);
    }

    /** Appends the explanation of {@code id}, in grey. Nothing for an id without one. */
    public static void describe(String id, Consumer<Component> out) {
        if (!described(id)) {
            return;
        }
        String base = key(id);
        out.accept(grey(Component.translatable(base)));
        if (Language.getInstance().has(base + ".2")) {
            out.accept(grey(Component.translatable(base + ".2")));
        }
        if (SuitIds.SURVEY_SCANNER.equals(id)) {
            out.accept(grey(Component.translatable(base + ".key", Component.keybind(SCANNER_KEY))));
        }
        if (plating(id)) {
            out.accept(grey(Component.translatable("item.nerospace.suit.tooltip.plating")));
            return;
        }
        SuitSlotRules.Rule rule = SuitSlotRules.rule(id, SuitPiece.HELMET);
        if (rule == null) {
            rule = SuitSlotRules.rule(id);
        }
        if (rule == null || rule.hidden() || rule.inert()) {
            return;
        }
        if (rule.kind() == SuitSlotKind.WEAVE) {
            out.accept(grey(Component.translatable("item.nerospace.suit.tooltip.weave", frame(rule.minFrame()))));
        } else if (rule.kind() == SuitSlotKind.LINING) {
            out.accept(grey(Component.translatable("item.nerospace.suit.tooltip.lining", frame(rule.minFrame()))));
        } else {
            out.accept(grey(Component.translatable("item.nerospace.suit.tooltip.fits",
                    Component.translatable("gui.nerospace.suit_panel.piece." + rule.piece().id),
                    frame(rule.minFrame()), rule.maxPerPiece())));
            out.accept(grey(ALWAYS_ON.contains(id)
                    ? Component.translatable("item.nerospace.suit.tooltip.always_on")
                    : Component.translatable("item.nerospace.suit.tooltip.toggle", Component.keybind(PANEL_KEY))));
        }
    }

    /** The explanation as one multi-line component, for a widget tooltip (which wraps and splits on newlines). */
    public static Component joined(String id) {
        MutableComponent out = Component.empty();
        boolean[] first = {true};
        describe(id, line -> {
            if (!first[0]) {
                out.append("\n");
            }
            first[0] = false;
            out.append(line);
        });
        return out;
    }

    private static Component frame(SuitFrame frame) {
        return Component.translatable("item.nerospace.suit.frame." + frame.name().toLowerCase(Locale.ROOT));
    }

    private static Component grey(MutableComponent text) {
        return text.withStyle(ChatFormatting.GRAY);
    }
}
